package ru.vtb.ppsa.block.model.dto.base;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum BlockingStatus {
  ACTIVATED("Activated"),
  CLOSED("Closed"),
  SLEEP("Sleep");

  private final String name;
}
