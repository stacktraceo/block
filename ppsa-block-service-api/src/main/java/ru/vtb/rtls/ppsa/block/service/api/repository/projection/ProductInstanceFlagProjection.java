package ru.vtb.rtls.ppsa.block.service.api.repository.projection;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductInstanceFlagProjection(
    UUID id,
    UUID productInstanceId,
    Boolean f229,
    Integer hasBlock,
    BigDecimal heldBalance
) {
}
