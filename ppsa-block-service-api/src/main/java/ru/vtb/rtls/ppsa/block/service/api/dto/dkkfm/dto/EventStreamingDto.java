package ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto;

import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;

public record EventStreamingDto(
    ProductInstanceEntity productInstance,
    String blockGuid
) {
}
