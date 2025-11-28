package ru.vtb.rtls.ppsa.block.service.api.repository;

import ru.vtb.rtls.ppsa.api.generator.repository.BaseRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.projection.RegisterProjection;
import ru.vtb.rtls.ppsa.dbmodel.enums.SubAccountTypeValues;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegistersEntity;

import java.util.Optional;
import java.util.UUID;

public interface RegistersRepository extends BaseRepository<RegistersEntity, UUID> {

  Optional<String> findCurrencyIsoLat3ByProduct(UUID productInstanceId);

  Optional<RegisterProjection> findSubRegisterProjByProductAndType(UUID productInstanceId, SubAccountTypeValues subRegisterType);

  Optional<UUID> findRegisterIdByProduct(UUID productInstanceId);

}
