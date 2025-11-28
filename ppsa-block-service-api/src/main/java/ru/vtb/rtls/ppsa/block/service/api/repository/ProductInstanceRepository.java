package ru.vtb.rtls.ppsa.block.service.api.repository;

import ru.vtb.rtls.ppsa.api.generator.repository.BaseRepository;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;

import java.util.Optional;
import java.util.UUID;

public interface ProductInstanceRepository extends BaseRepository<ProductInstanceEntity, UUID> {

  Optional<ProductInstanceEntity> findByIdWithLock(UUID productId);

}
