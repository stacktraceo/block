package ru.vtb.rtls.ppsa.block.service.api.kafka.sender;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.kafka.support.SendResult;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;
import ru.vtb.rtls.ppsa.observability.metrics.core.api.CounterProcessor;
import ru.vtb.rtls.ppsa.observability.metrics.core.helpers.CounterPattern;
import ru.vtb.rtls.ppsa.observability.metrics.core.helpers.CounterTagPattern;
import ru.vtb.rtls.ppsa.ppsalogicmodel.Event;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static ru.vtb.ppsa.block.util.RequestConstants.Header.X_MDM_ID;
import static ru.vtb.rtls.ppsa.block.service.api.metric.CustomMetrics.EVENT_SEND_SUCCESS;
import static ru.vtb.rtls.ppsa.block.service.api.metric.CustomMetrics.EVENT_SEND_ERROR;
import static ru.vtb.rtls.ppsa.block.service.api.metric.CustomMetrics.TOPIC_NAME;

@SuppressFBWarnings("THROWS_METHOD_THROWS_RUNTIMEEXCEPTION")
@Slf4j
@Component
@RequiredArgsConstructor
public class KafkaEventSender {

  private static final int KAFKA_SEND_TIMEOUT_SECONDS = 30;

  @Value("${app.ppsa.topic}")
  private String eventTopic;

  private final CounterProcessor counterProcessor;
  private final KafkaTemplate<String, Event> kafkaTemplate;

  public void sendEvent(Event event) {
    String mdmId = getMdmIdOwner(event);

    Message<Event> message = MessageBuilder.withPayload(event)
        .setHeader(KafkaHeaders.TOPIC, eventTopic)
        .setHeader(KafkaHeaders.KEY, mdmId)
        .setHeader(X_MDM_ID, mdmId)
        .build();

    log.info("Отправка события в Kafka ppsa-instance: mdmId='{}'", mdmId);

    if (trySendEvent(message)) {
      log.info("Событие успешно отправлено в Kafka ppsa-instance: mdmId='{}'", mdmId);
      incrementMetric(EVENT_SEND_SUCCESS.setTags(List.of(new CounterTagPattern(TOPIC_NAME, eventTopic))));
      return;
    }

    incrementMetric(EVENT_SEND_ERROR.setTags(List.of(new CounterTagPattern(TOPIC_NAME, eventTopic))));
    throw new RuntimeException("Kafka send failed");
  }

  private boolean trySendEvent(Message<Event> message) {
    try {
      CompletableFuture<SendResult<String, Event>> future = kafkaTemplate.send(message);
      future.get(KAFKA_SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
      return true;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      log.error("Поток был прерван при ожидании подтверждения Kafka", e);
      return false;
    } catch (Exception e) {
      log.error("Ошибка при отправке в Kafka", e);
      return false;
    }
  }

  private void incrementMetric(CounterPattern pattern) {
    if (counterProcessor != null) {
      counterProcessor.increment(pattern);
    }
  }

  private static String getMdmIdOwner(Event event) {
    return event.getProductInstance()
        .getObject()
        .getParticipants()
        .get(0)
        .getParty()
        .getId()
        .getId();
  }
}
