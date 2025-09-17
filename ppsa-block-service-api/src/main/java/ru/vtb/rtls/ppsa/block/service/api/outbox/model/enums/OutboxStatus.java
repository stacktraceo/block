package ru.vtb.rtls.ppsa.block.service.api.outbox.model.enums;

public enum OutboxStatus {
    CREATED,
    SENT,
    PROCESSED,
    ERROR;

  private OutboxStatus() {
  }
}
