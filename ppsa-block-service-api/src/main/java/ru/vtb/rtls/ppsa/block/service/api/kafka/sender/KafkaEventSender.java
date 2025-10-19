package ru.vtb.rtls.ppsa.block.service.api.kafka.sender;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;
import ru.vtb.rtls.ppsa.ppsalogicmodel.Event;

import static ru.vtb.ppsa.block.util.RequestConstants.Header.X_MDM_ID;

@Slf4j
@Component
@RequiredArgsConstructor
public class KafkaEventSender {

  @Value("${app.ppsa.topic}")
  private String eventTopic;

  private final KafkaTemplate<String, Event> kafkaTemplate;

  public void sendEvent(Event event) {
    String mdmId = getMdmIdOwner(event);
    try {
      Message<Event> message = MessageBuilder.withPayload(event)
          .setHeader(KafkaHeaders.TOPIC, eventTopic)
          .setHeader(KafkaHeaders.KEY, mdmId)
          .setHeader(X_MDM_ID, mdmId)
          .build();

      log.info("Отправка события в Kafka ppsa-instance: key='{}'", mdmId);

      kafkaTemplate.send(message);

      log.info("Событие успешно отправлено в Kafka ppsa-instance: key='{}'", mdmId);

    } catch (Exception e) {
      log.error("Ошибка при отправке события в Kafka: key='{}'", mdmId, e);
      throw e;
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
