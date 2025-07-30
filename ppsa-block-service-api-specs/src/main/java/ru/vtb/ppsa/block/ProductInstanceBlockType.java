package ru.vtb.ppsa.block;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

// temporary class which will be removed as soon as corresponding dictionary is created
@Getter
@RequiredArgsConstructor
public enum ProductInstanceBlockType {
  ARREST_ID,
  ARREST_ID_ARBTR,
  TECHARREST_FNS_2,
  TECHARREST_FNS_3,
  TECHARREST_FNS_4,
  TECHARREST_DEP_FNS_2,
  TECHARREST_DEP_FNS_3,
  TECHARREST_DEP_FNS_4,
  TECHARREST_ID_1,
  TECHARREST_ID_2,
  TECHARREST_ID_3,
  TECHARREST_ID_4,
  TECHARREST_ID_5,
  SUSPENSION_DEATH,
  COURT_ID,
  COURT_ID_ARBTR,
  BANKRUPT;

  public static ProductInstanceBlockType getByNameIgnoringCase(String name) {
    return Arrays.stream(ProductInstanceBlockType.values())
        .filter(blockType -> blockType.name().equalsIgnoreCase(name))
        .findFirst()
        .orElse(null);
  }
}
