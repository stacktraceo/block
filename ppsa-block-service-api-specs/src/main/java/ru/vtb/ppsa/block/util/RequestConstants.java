package ru.vtb.ppsa.block.util;

import lombok.experimental.UtilityClass;

@UtilityClass
public final class RequestConstants {

  @UtilityClass
  public static final class Header {

    public static final String X_CALL_ID = "x-call-id";
    public static final String X_MDM_ID = "x-mdm-id";
    public static final String X_INITIATOR_SERVICE = "x-initiator-service";
    public static final String X_INITIATOR_HOST = "x-initiator-host";
    public static final String X_MESSAGE_ID = "x-message-id";

  }
}
