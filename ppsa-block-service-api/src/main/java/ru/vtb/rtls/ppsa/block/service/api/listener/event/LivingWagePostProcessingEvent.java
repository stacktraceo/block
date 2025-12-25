package ru.vtb.rtls.ppsa.block.service.api.listener.event;

import java.util.UUID;

public record LivingWagePostProcessingEvent(
    UUID productInstanceId,
    UUID conditionId,
    String mdmId,
    boolean recalculationFirstDayOfMonth) {
}
