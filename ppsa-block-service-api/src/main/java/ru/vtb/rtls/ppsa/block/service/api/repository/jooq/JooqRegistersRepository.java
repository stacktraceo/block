package ru.vtb.rtls.ppsa.block.service.api.repository.jooq;

import org.jooq.DSLContext;
import org.jooq.TableField;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;
import ru.vtb.rtls.ppsa.api.generator.repository.AbstractBaseRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.RegistersRepository;
import ru.vtb.rtls.ppsa.dbmodel.config.JooqMasterProperties;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegistersEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.records.RegistersRecord;

import java.util.UUID;

import static ru.vtb.rtls.ppsa.generated.jooq.Tables.REGISTERS;

@Repository
public class JooqRegistersRepository
    extends AbstractBaseRepository<RegistersEntity, UUID, RegistersRecord>
    implements RegistersRepository {

  public JooqRegistersRepository(JooqMasterProperties prop, @Qualifier("dslContext") DSLContext dsl) {
    super(prop.getBatchSize(), RegistersEntity.class, REGISTERS, dsl, RegistersEntity::getId);
  }

  @Override
  protected TableField<RegistersRecord, UUID> getIdField() {
    return REGISTERS.ID;
  }

  public RegistersRecord findByIdProductInstanceId(UUID productInstanceId) {
    if (productInstanceId == null) {
      return null;
    }
    return dsl.selectFrom(REGISTERS)
        .where(REGISTERS.PRODUCT_INSTANCE_ID.eq(productInstanceId))
        .fetchOne();
  }

  public RegistersEntity findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(UUID productInstanceId, boolean isMain) {
    if (productInstanceId == null) {
      return null;
    }
    return dsl.selectFrom(REGISTERS)
        .where(REGISTERS.PRODUCT_INSTANCE_ID.eq(productInstanceId))
        .and(isMain ? REGISTERS.MAIN_REGISTER_ID.isNull() : REGISTERS.MAIN_REGISTER_ID.isNotNull())
        .and(REGISTERS.END_DATE.isNull())
        .fetchOneInto(RegistersEntity.class);
  }
}
