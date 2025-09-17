package ru.vtb.rtls.ppsa.block.service.api.outbox.handler;

import lombok.RequiredArgsConstructor;
import ru.vtb.rtls.ppsa.block.service.api.outbox.model.dao.OutboxDao;

import java.util.UUID;

@RequiredArgsConstructor
public class OutboxMessageHandler {

  private final OutboxDao outboxDao;

  public UUID sendMessage(
          String client,
          String direction,
          String topic,
          String msgKey,
          String msgPayload,
          String headers
  ) {
    return outboxDao.insert(client, direction, topic, msgKey, msgPayload, headers);
  }
}
