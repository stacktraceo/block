
package ru.vtb.rtls.ppsa.block.service.api.repository.projection;

import ru.vtb.rtls.ppsa.dbmodel.enums.ConditionStatus;

import java.util.UUID;

public record ProductInstanceConditionProjection(
    UUID id,
    UUID productInstanceId,
    ConditionStatus status
) {
}
