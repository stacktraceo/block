package ru.vtb.rtls.ppsa.block.service.api.repository.jooq;

import org.jooq.DSLContext;
import org.jooq.TableField;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;
import ru.vtb.rtls.ppsa.api.generator.repository.AbstractBaseRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.DistCurrenciesRepository;
import ru.vtb.rtls.ppsa.dbmodel.config.JooqMasterProperties;
import ru.vtb.rtls.ppsa.dictionary.model.generated.jooq.tables.pojos.DictCurrenciesEntity;
import ru.vtb.rtls.ppsa.dictionary.model.generated.jooq.tables.records.DictCurrenciesRecord;

import java.util.UUID;

import static ru.vtb.rtls.ppsa.dictionary.model.generated.jooq.Tables.DICT_CURRENCIES;

@Repository
public class JooqDictCurrenciesRepository
        extends AbstractBaseRepository<DictCurrenciesEntity, UUID, DictCurrenciesRecord>
        implements DistCurrenciesRepository {

  public JooqDictCurrenciesRepository(JooqMasterProperties prop, @Qualifier("dslContext") DSLContext dsl) {
    super(prop.getBatchSize(), DictCurrenciesEntity.class, DICT_CURRENCIES, dsl, DictCurrenciesEntity::getId);
  }

  @Override
  protected TableField<DictCurrenciesRecord, UUID> getIdField() {
    return DICT_CURRENCIES.ID;
  }
}
