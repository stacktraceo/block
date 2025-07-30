package ru.vtb.rtls.ppsa.block.service.api.utils;

public record ErrorCode(Integer code, String message) {
  public ErrorCode(Integer code, String message) {
    this.code = code;
    this.message = message;
  }

  public Integer code() {
    return this.code;
  }

  public String message() {
    return this.message;
  }
}
