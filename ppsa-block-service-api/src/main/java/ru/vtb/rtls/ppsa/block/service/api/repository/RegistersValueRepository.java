package ru.vtb.rtls.ppsa.block.service.api.repository;

import ru.vtb.rtls.ppsa.api.generator.repository.BaseRepository;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegisterValuesEntity;

import java.util.UUID;

public interface RegistersValueRepository extends BaseRepository<RegisterValuesEntity, UUID> {
}
