package ru.vtb.rtls.ppsa.block.service.api.repository;

import ru.vtb.rtls.ppsa.api.generator.repository.BaseRepository;
import ru.vtb.rtls.ppsa.dictionary.model.generated.jooq.tables.pojos.DictCurrenciesEntity;

import java.util.UUID;

public interface DistCurrenciesRepository extends BaseRepository<DictCurrenciesEntity, UUID> {

}
