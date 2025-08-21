package ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.enums;

import com.fasterxml.jackson.annotation.JsonValue;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum RequestType {
  BLOCK(1),
  UNBLOCK(2);

  private final int extValue;

  @JsonValue
  public int getExtValue() {
    return extValue;
  }
}
