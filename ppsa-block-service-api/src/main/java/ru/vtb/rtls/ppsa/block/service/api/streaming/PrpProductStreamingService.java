package ru.vtb.rtls.ppsa.block.service.api.streaming;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class PrpProductStreamingService {

  public void sendEvent(String messageKey, String message, String direction, String topic, Map<String, String> headers) {
    try {
      // TODO добавить pubsubOutboxMessageHandler
      log.warn("TODO");
    } catch (RuntimeException e) {
      log.error("Событие с id={} - Ошибка при отправке в pubsub_outbox: {}", messageKey, e.getMessage(), e);
    }
    log.debug("Событие с id={} отправлено в pubsub_outbox", messageKey);
  }

}

