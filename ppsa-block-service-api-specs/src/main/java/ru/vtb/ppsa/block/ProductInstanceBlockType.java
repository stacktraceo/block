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
  ARREST_FNS_00,
  ARREST_FNS_01,
  ARREST_FTS,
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
  TECHARREST_ID_ARBTR_1,
  TECHARREST_ID_ARBTR_2,
  TECHARREST_ID_ARBTR_3,
  TECHARREST_ID_ARBTR_4,
  TECHARREST_ID_ARBTR_5,
  SUSPENSION_DEATH,
  SUSPENSION_FNS_00,
  SUSPENSION_FNS_02,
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
