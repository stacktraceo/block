package ru.vtb.rtls.ppsa.block.service.api.exception;

public class KafkaJsonParseException extends RuntimeException {
  public KafkaJsonParseException(String message) {
    super(message);
  }
}
