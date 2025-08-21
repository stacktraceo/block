package ru.vtb.rtls.ppsa.block.service.api.dto;

import ru.vtb.rtls.ppsa.dbmodel.enums.InstanceStatus;

import java.time.LocalDate;
import java.util.UUID;

public record ProductInstancePrpDto(UUID id,
                                    String mdmIdOwner,
                                    String mdmIdTrustedPerson,
                                    InstanceStatus status,
                                    String dictCurrencyCode,
                                    LocalDate conclusionDate,
                                    Integer revocationInfo,
                                    LocalDate revocationTime,
                                    UUID dictBranchId,
                                    String dictDivisionId,
                                    String classId,
                                    String productInstancesNumber,
                                    String applicationId,
                                    UUID productId) {
}
