package ru.vtb.rtls.ppsa.block.service.api.repository;

import ru.vtb.rtls.ppsa.api.generator.repository.BaseRepository;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceBlocksEntity;

import java.util.UUID;

public interface ProductInstanceBlockRepository extends BaseRepository<ProductInstanceBlocksEntity, UUID> {
}
