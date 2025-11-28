package ru.vtb.rtls.ppsa.block.service.api.listener.event;

import java.util.UUID;

public record CreateLwPostProcessingEvent(UUID productInstanceId, UUID conditionId) {
}
