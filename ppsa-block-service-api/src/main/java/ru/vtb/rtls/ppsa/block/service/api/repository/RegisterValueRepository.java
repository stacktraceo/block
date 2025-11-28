package ru.vtb.rtls.ppsa.block.service.api.repository;

import ru.vtb.rtls.ppsa.api.generator.repository.BaseRepository;
import ru.vtb.rtls.ppsa.dbmodel.enums.BalanceTypeValues;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegisterValuesEntity;

import java.util.UUID;

public interface RegisterValueRepository extends BaseRepository<RegisterValuesEntity, UUID> {

  RegisterValuesEntity findByRegisterIdAndBusinessDayNow(UUID registerId, BalanceTypeValues type);

}
