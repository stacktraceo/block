
package ru.vtb.rtls.ppsa.block.service.api.repository.projection;

import java.util.UUID;

public record ProductInstanceConditionProjection(
    UUID id,
    UUID productInstanceId
) {
}
