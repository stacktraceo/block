package ru.vtb.ppsa.block;

import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static ru.vtb.ppsa.block.ProductInstanceBlockType.ARREST_FNS_00;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.ARREST_FNS_01;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.ARREST_FTS;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.ARREST_ID;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.ARREST_ID_ARBTR;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.COURT_ID;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.COURT_ID_ARBTR;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.SUSPENSION_DEATH;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.SUSPENSION_FNS_00;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.SUSPENSION_FNS_02;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_DEP_FNS_2;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_DEP_FNS_3;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_DEP_FNS_4;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_FNS_2;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_FNS_3;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_FNS_4;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_ID_1;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_ID_2;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_ID_3;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_ID_4;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_ID_5;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_ID_ARBTR_1;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_ID_ARBTR_2;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_ID_ARBTR_3;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_ID_ARBTR_4;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_ID_ARBTR_5;

public enum RestrictionGroup {
  ARREST(Set.of(ARREST_ID, ARREST_ID_ARBTR, ARREST_FNS_00,
          ARREST_FNS_01, ARREST_FTS)),
  TECHARREST(Set.of(TECHARREST_FNS_2,
          TECHARREST_FNS_3, TECHARREST_FNS_4, TECHARREST_DEP_FNS_2,
          TECHARREST_DEP_FNS_3, TECHARREST_DEP_FNS_4, TECHARREST_ID_1,
          TECHARREST_ID_2, TECHARREST_ID_3, TECHARREST_ID_4,
          TECHARREST_ID_5, TECHARREST_ID_ARBTR_1, TECHARREST_ID_ARBTR_2,
          TECHARREST_ID_ARBTR_3, TECHARREST_ID_ARBTR_4, TECHARREST_ID_ARBTR_5)),
  SUSPENSION(Set.of(SUSPENSION_DEATH,
          SUSPENSION_FNS_00, SUSPENSION_FNS_02)),
  COURT(Set.of(COURT_ID, COURT_ID_ARBTR)),
  BANKRUPT(Set.of(ProductInstanceBlockType.BANKRUPT)),
  OTHER(null);

  Set<String> validBlockTypes;

  RestrictionGroup(Set<ProductInstanceBlockType> blockTypes) {
    if (blockTypes != null) {
      validBlockTypes = blockTypes.stream().map(ProductInstanceBlockType::name).collect(Collectors.toSet());
    }
  }

  public static RestrictionGroup getRestrictionGroup(String name) {
    String upperCaseName = StringUtils.upperCase(name);
    return Arrays.stream(RestrictionGroup.values())
        .filter(group ->  group.validBlockTypes != null)
        .filter(group -> group.validBlockTypes.contains(upperCaseName))
        .findFirst()
        .orElse(OTHER);
  }
}
