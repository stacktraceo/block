package ru.vtb.rtls.ppsa.block.service.api.kafka;

import com.fasterxml.jackson.core.JacksonException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.DkkfmRequestDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.DkkfmResponseAckRequestDto;
import ru.vtb.rtls.ppsa.block.service.api.exception.DkkfmDtoValidationException;
import ru.vtb.rtls.ppsa.block.service.api.exception.KafkaJsonParseException;
import ru.vtb.rtls.ppsa.block.service.api.service.dkkfm.DkkfmBlockingServiceFacade;
import ru.vtb.rtls.ppsa.block.service.api.service.validator.ValidationService;
import ru.vtb.rtls.ppsa.observability.audit.service.SingleMessageAuditService;
import ru.vtb.rtls.ppsa.observability.metrics.infrastructure.annotation.Metric;
import ru.vtb.rtls.ppsa.observability.metrics.infrastructure.processor.MethodMetricProcessor;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static ru.vtb.rtls.ppsa.block.service.api.metric.BlockMetricNames.DKKFM;
import static ru.vtb.rtls.ppsa.observability.log.util.MdcKeys.PI_ID;
import static ru.vtb.rtls.ppsa.observability.log.util.MdcKeys.MDM_ID;

@SuppressFBWarnings("THROWS_METHOD_THROWS_RUNTIMEEXCEPTION")
@Slf4j
@Component
@ConditionalOnProperty(value = "dkkfm.enabled", havingValue = "true")
@RequiredArgsConstructor
public class DkkfmKafkaListener {
  private static final String REGEX = "^(.*: expected close marker for.*start marker at)(?:.|\\n|\\r|)*(line:.*)$";
  private static final Pattern PATTERN = Pattern.compile(REGEX, Pattern.CASE_INSENSITIVE | Pattern.MULTILINE);
  private static final String SENSITIVE_DATA_REPLACEMENT = "$1(...данные удалены, так как имеется чувствительная информация...)$2";

  private final DkkfmBlockingServiceFacade serviceFacade;
  private final ObjectMapper objectMapper;
  private final ValidationService validationService;
  private final SingleMessageAuditService auditService;

  @Metric(processor = MethodMetricProcessor.class, name = DKKFM,
      initErrorCodes = {905, 917, 918, 919, 1600, 1629}
  )
  @KafkaListener(
      topics = "${dkkfm.request-topic}",
      groupId = "${dkkfm.kafka.consumer.group-id}-request"
  )
  public void listenRequestTopic(ConsumerRecord<String, String> record) {
    log.debug("Received request topic: {}. Key: {}", record.topic(), record.key());
    DkkfmRequestDto dkkfmRequestDto = convertMessage(record.value(), DkkfmRequestDto.class);
    String clientId = "";
    String productInstanceId = "";
    if (dkkfmRequestDto.getProducts() != null) {
      clientId = dkkfmRequestDto.getProducts().get(0).getClientId() != null ? dkkfmRequestDto
        .getProducts().get(0).getClientId() : "";
      productInstanceId = dkkfmRequestDto.getProducts().get(0).getProductId() != null ? dkkfmRequestDto
        .getProducts().get(0).getProductId().toString() : "";
    }
    MDC.put(MDM_ID, clientId);
    MDC.put(PI_ID, productInstanceId);
    auditService.executeAuditProcess(
        "PPSA_BLOCK_DKKFM_REQUEST",
        getAdditionalParams(record),
        () -> {
          handleRequestTopicMessage(record);
          return null;
        });
  }

  @KafkaListener(
      topics = "${dkkfm.response-acknowledgment-topic}",
      clientIdPrefix = "dkkfm-response-ack-consumer",
      groupId = "${dkkfm.kafka.consumer.group-id}-response-ack"
  )
  public void listenResponseAcknowledgmentTopic(ConsumerRecord<String, String> record) {
    log.debug("Received request topic: {}. Key: {}", record.topic(), record.key());

    auditService.executeAuditProcess(
        "PPSA_BLOCK_DKKFM_RESP_ACK",
        getAdditionalParams(record),
        () -> {
          handleResponseAckTopicMessage(record);
          return null;
        });
  }

  private void handleRequestTopicMessage(ConsumerRecord<String, String> record) {
    DkkfmRequestDto dto = convertMessage(record.value(), DkkfmRequestDto.class);

    String flkErrors = validationService.validateDto(dto);
    if (flkErrors != null) {
      String mdmId = "";
      if (dto.getRequest() != null) {
        mdmId = dto.getRequest().getClientId();
      }
      log.info("Объект в запросе (mdmdId={}) не валидный. Прерываем обработку.", mdmId);
      throw new DkkfmDtoValidationException(flkErrors);
    }

    try {
      serviceFacade.processRequest(dto);
    } catch (RuntimeException e) {
      log.error(e.getMessage());
      throw e;
    }
  }

  private void handleResponseAckTopicMessage(ConsumerRecord<String, String> record) {
    DkkfmResponseAckRequestDto dto = convertMessage(record.value(), DkkfmResponseAckRequestDto.class);

    String flkErrors = validationService.validateDto(dto);
    if (flkErrors != null) {
      String mdmId = "";
      if (dto.getTechResponse() != null) {
        DkkfmRequestDto requestDto = convertMessage(record.value(), DkkfmRequestDto.class);
        mdmId = requestDto.getRequest().getClientId();
      }
      log.info("Объект в запросе (mdmdId={}) не валидный. Прерываем обработку", mdmId);
      throw new DkkfmDtoValidationException(flkErrors);
    }

    serviceFacade.processResponseAck(dto);
  }

  private Map<String, Object> getAdditionalParams(ConsumerRecord<String, String> record) {
    String key = record.key();
    if (key == null) {
      key = "Не задан";
    }
    return Map.of("kafkaKey", key);
  }

  /**
   * Конвертация JSON в DTO.
   */
  private <T> T convertMessage(String message, Class<T> clazz) {
    try {
      return objectMapper.readValue(message, clazz);
    } catch (JacksonException e) {
      clearLocation(e);
      clearLocation(e.getCause());
      String errorMessage = removeSensitiveInfo(e.getMessage());
      throw new KafkaJsonParseException(errorMessage);
    }
  }

  private String removeSensitiveInfo(String message) {
    Matcher matcher = PATTERN.matcher(message);
    return matcher.replaceAll(SENSITIVE_DATA_REPLACEMENT);
  }

  private void clearLocation(Throwable t) {
    if (t instanceof JsonProcessingException jpe) {
      // Очистка поля location в JacksonException и его потомках, так как в нем может находиться JSON с незамаскированными данными.
      jpe.clearLocation();
    }
  }
}
