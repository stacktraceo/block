package ru.vtb.ppsa.block.base;

public enum InstanceStatus {
  ACTIVATED,
  PREPAREDFORCLOSE,
  CLOSED,
  DEACTIVATED,
  DRAFT,
  RSGM_ACTIVATED,
  RSGM_PREPAREDFORCLOSE,
  RSGM_CLOSED,
  RSGM_DEACTIVATED,
  RSGM_DRAFT;

  private static final String RSGM_PREFIX = "RSGM_";

  private InstanceStatus() {
  }

  public static InstanceStatus getRsgmByRegularStatus(InstanceStatus status) {
    return status == null ? null : valueOf("RSGM_" + status.name());
  }

  public static InstanceStatus getRegularByRsgmStatus(InstanceStatus status) {
    if (status == null) {
      return null;
    } else {
      String regularStatusName = status.name().replace("RSGM_", "");
      return valueOf(regularStatusName);
    }
  }
}
