package ru.vtb.rtls.ppsa.block.service.api.utils;

import lombok.experimental.UtilityClass;
import ru.vtb.ppsa.block.ProductInstanceBlockType;

import java.util.Set;

import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_FNS_2;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_FNS_3;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_FNS_4;

@UtilityClass
public final class Constants {
  public static final class Systems {
    public static final String PPSA = "PPSA";
    public static final String SAVC = "SAVC";
    public static final String OCBA = "OCBA";
    public static final String MDMP = "MDMP";
    public static final String CSRB = "CSRB";
    public static final String FMBS = "FMBS";
    public static final String ASAF = "ASAF";
    public static final String CNTS = "CNTS";
    public static final String DKKFM = "DKKFM";
    public static final String PPSA_BLOCK = "ppsa-block";
  }

  public static final class BlockingConstants {
    public static final String TAX_COLL = "TAX-COLL";
    public static final String CNTS_DECR = "CNTS_DECR";
    public static final Set<ProductInstanceBlockType> TECHARREST_FNS = Set.of(TECHARREST_FNS_2, TECHARREST_FNS_3, TECHARREST_FNS_4);
  }

  public static final class CurrencyCodes {
    public static final String RUB = "RUB";
  }
}
