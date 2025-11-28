package ru.vtb.rtls.ppsa.block.service.api.repository.projection;

import ru.vtb.rtls.ppsa.dbmodel.enums.SubAccountTypeValues;

import java.time.LocalDate;
import java.util.UUID;

public record RegisterProjection(
    UUID id,
    UUID productInstanceId,
    SubAccountTypeValues subRegisterType,
    LocalDate endDate,
    UUID mainRegisterId
) {
}
