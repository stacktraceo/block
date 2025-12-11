package ru.vtb.ppsa.block.model.dto.livingwage.recalculation;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record ConditionRecalculationDto(@NotNull UUID conditionId, @NotNull UUID productInstanceId) {
}
