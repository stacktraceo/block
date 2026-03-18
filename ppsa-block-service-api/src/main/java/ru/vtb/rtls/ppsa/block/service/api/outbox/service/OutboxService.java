package ru.vtb.rtls.ppsa.block.service.api.outbox.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.vtb.rtls.ppsa.block.service.api.configuration.properties.DkkfmProperties;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.DkkfmResponseDto;
import ru.vtb.rtls.ppsa.block.service.api.outbox.handler.OutboxMessageHandler;

import java.util.Map;
import java.util.UUID;

import static ru.vtb.rtls.ppsa.block.service.api.utils.Constants.Systems.DKKFM;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constants.Systems.PPSA;

@SuppressFBWarnings({"THROWS_METHOD_THROWS_CLAUSE_BASIC_EXCEPTION"})
@Slf4j
@Service
@RequiredArgsConstructor
public class OutboxService {

  private final ObjectMapper objectMapper;
  private final DkkfmProperties dkkfmProperties;
  private final OutboxMessageHandler pubsubOutboxMessageHandler;

  public void sendMessage(String messageKey,
                          Object messageDto,
                          Map<String, String> headers) throws Exception {
    UUID id;
    String direction;
    String topic;
    String mdmId = ((DkkfmResponseDto) messageDto).getResponse()
        .getClientId() != null ? ((DkkfmResponseDto) messageDto).getResponse().getClientId() : "";
    try {
      direction = dkkfmProperties.getOutbox().getDirection();
      topic = dkkfmProperties.getResponseTopic();
      id = pubsubOutboxMessageHandler.sendMessage(
          PPSA,
          DKKFM,
          topic,
          messageKey,
          objectMapper.writeValueAsString(messageDto),
          objectMapper.writeValueAsString(headers)
      );
    } catch (Exception e) {
      log.error("Ошибка при отправке сообщения в pubsub_outbox (messageKey='{}'): {} mdmId='{}", messageKey, e.getMessage(), mdmId, e);
      throw e;
    }
    log.info("Сообщение отправлено в pubsub_outbox: id='{}' msg_key='{}' direction='{}' topic='{}' mdmdId='{}'",
            id.toString(), messageKey, direction, topic, mdmId);
  }

}
