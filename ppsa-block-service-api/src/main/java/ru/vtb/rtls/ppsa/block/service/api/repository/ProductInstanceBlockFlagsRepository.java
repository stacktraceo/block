package ru.vtb.rtls.ppsa.block.service.api.repository;

import ru.vtb.rtls.ppsa.api.generator.repository.BaseRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.projection.ProductInstanceFlagProjection;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceFlagsEntity;

import java.util.Optional;
import java.util.UUID;

public interface ProductInstanceBlockFlagsRepository extends BaseRepository<ProductInstanceFlagsEntity, UUID> {

  // TODO переделать на Optional
  ProductInstanceFlagsEntity findByProduct(UUID productInstanceId);

  Optional<ProductInstanceFlagProjection> findProjByProduct(UUID productInstanceId);

}
