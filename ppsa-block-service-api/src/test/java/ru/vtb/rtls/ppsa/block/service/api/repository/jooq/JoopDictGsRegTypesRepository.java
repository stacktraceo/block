package ru.vtb.rtls.ppsa.block.service.api.repository.jooq;

import org.jooq.DSLContext;
import org.jooq.TableField;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;
import ru.vtb.rtls.ppsa.api.generator.repository.AbstractBaseRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.DictGsRegtypesRepository;
import ru.vtb.rtls.ppsa.dbmodel.config.JooqMasterProperties;
import ru.vtb.rtls.ppsa.dictionary.model.generated.jooq.tables.pojos.DictGsRegtypesEntity;
import ru.vtb.rtls.ppsa.dictionary.model.generated.jooq.tables.records.DictGsRegtypesRecord;

import java.util.UUID;

import static ru.vtb.rtls.ppsa.dictionary.model.generated.jooq.Tables.DICT_GS_REGTYPES;

@Repository
public class JoopDictGsRegTypesRepository
        extends AbstractBaseRepository<DictGsRegtypesEntity, UUID, DictGsRegtypesRecord>
      implements DictGsRegtypesRepository {
  public JoopDictGsRegTypesRepository(JooqMasterProperties prop, @Qualifier("dslContext") DSLContext dsl) {
    super(prop.getBatchSize(), DictGsRegtypesEntity.class, DICT_GS_REGTYPES, dsl, DictGsRegtypesEntity::getId);
  }

  @Override
  protected TableField<DictGsRegtypesRecord, UUID> getIdField() {
    return DICT_GS_REGTYPES.ID;
  }
}
