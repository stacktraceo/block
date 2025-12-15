package ru.vtb.rtls.ppsa.block.service.api.repository;

import ru.vtb.rtls.ppsa.api.generator.repository.BaseRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.projection.ProductInstanceConditionProjection;
import ru.vtb.rtls.ppsa.dbmodel.enums.ConditionStatus;
import ru.vtb.rtls.ppsa.dbmodel.enums.ConditionType;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceConditionsEntity;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface ProductInstanceConditionsRepository extends BaseRepository<ProductInstanceConditionsEntity, UUID> {

  int countByProductAndConditionType(UUID productInstanceId, ConditionType conditionType);

  void updateEndDateByProductAndConditionType(UUID productInstanceId, ConditionType conditionType,
                                              Instant endTime);

  Optional<ProductInstanceConditionProjection> findLastProjByProductAndConditionType(
      UUID productInstanceId, ConditionType conditionType);

  void updateStatusById(UUID conditionId, ConditionStatus status);

  Optional<ProductInstanceConditionProjection> findByProjById(UUID conditionId);

  boolean existsByProductAndMessageId(UUID productInstanceId, UUID messageId);

}
