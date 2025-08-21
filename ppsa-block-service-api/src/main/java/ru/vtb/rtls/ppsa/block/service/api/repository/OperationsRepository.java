package ru.vtb.rtls.ppsa.block.service.api.repository;

import ru.vtb.rtls.ppsa.api.generator.repository.BaseRepository;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.OperationsEntity;

import java.util.UUID;

public interface OperationsRepository extends BaseRepository<OperationsEntity, UUID> {
}
