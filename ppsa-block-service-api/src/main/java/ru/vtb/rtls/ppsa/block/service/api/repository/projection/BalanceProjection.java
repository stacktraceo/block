package ru.vtb.rtls.ppsa.block.service.api.repository.projection;

import java.math.BigDecimal;
import java.util.UUID;

public record BalanceProjection(
    UUID id,
    UUID productId,
    BigDecimal value,
    UUID lastOperationId
) {
}
