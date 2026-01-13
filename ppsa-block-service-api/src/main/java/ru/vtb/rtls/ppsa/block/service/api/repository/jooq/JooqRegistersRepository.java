package ru.vtb.rtls.ppsa.block.service.api.repository.jooq;

import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.TableField;
import org.jooq.impl.DSL;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;
import ru.vtb.rtls.ppsa.api.generator.repository.AbstractBaseRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.RegistersRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.projection.RegisterProjection;
import ru.vtb.rtls.ppsa.dbmodel.config.JooqMasterProperties;
import ru.vtb.rtls.ppsa.dbmodel.enums.SubAccountTypeValues;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegistersEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.records.RegistersRecord;

import java.util.Optional;
import java.util.UUID;

import static org.jooq.impl.DSL.field;
import static ru.vtb.rtls.ppsa.dictionary.model.generated.jooq.Tables.DICT_CURRENCIES;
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
    if (isMain) {
      return dsl.selectFrom(REGISTERS)
          .where(getRegisterCondition(productInstanceId))
          .and(REGISTERS.MAIN_REGISTER_ID.isNull())
          .fetchOneInto(RegistersEntity.class);
    } else {
      return dsl.selectFrom(REGISTERS)
          .where(getRegisterCondition(productInstanceId))
          .and(REGISTERS.MAIN_REGISTER_ID.isNotNull())
          .and(REGISTERS.SUB_REGISTER_TYPE.eq(SubAccountTypeValues.BLOCKED_SUMM))
          .fetchOneInto(RegistersEntity.class);
    }
  }

  private Condition getRegisterCondition(UUID productInstanceId) {
    return REGISTERS.PRODUCT_INSTANCE_ID.eq(productInstanceId)
        .and(REGISTERS.END_DATE.isNull());
  }

  @Override
  public Optional<String> findCurrencyIsoLat3ByProduct(UUID productInstanceId) {
    return dsl.select(DICT_CURRENCIES.ISO_LAT3)
        .from(DICT_CURRENCIES)
        .join(REGISTERS)
        .on(field(DICT_CURRENCIES.ID).eq(field(REGISTERS.DICT_CURRENCY))
            .and(field(REGISTERS.PRODUCT_INSTANCE_ID).eq(productInstanceId))
            .and(field(REGISTERS.SUB_REGISTER_TYPE).isNull()))
        .fetchOptionalInto(String.class);
  }

  @Override
  public Optional<RegisterProjection> findSubRegisterProjByProductAndType(UUID productInstanceId,
                                                                          SubAccountTypeValues subRegisterType) {
    return dsl.select(REGISTERS.ID, REGISTERS.PRODUCT_INSTANCE_ID, REGISTERS.SUB_REGISTER_TYPE,
            REGISTERS.END_DATE, REGISTERS.MAIN_REGISTER_ID)
        .from(REGISTERS)
        .where(REGISTERS.SUB_REGISTER_TYPE.eq(subRegisterType)
            .and(REGISTERS.PRODUCT_INSTANCE_ID.eq(productInstanceId)))
        .fetchOptionalInto(RegisterProjection.class);
  }

  @Override
  public Optional<UUID> findRegisterIdByProduct(UUID productInstanceId) {
    return dsl.select(REGISTERS.ID)
        .from(REGISTERS)
        .where(REGISTERS.SUB_REGISTER_TYPE.isNull()
            .and(REGISTERS.PRODUCT_INSTANCE_ID.eq(productInstanceId)))
        .fetchOptionalInto(UUID.class);
  }

  public void incrementMainRegisterEtag(UUID productInstanceId) {
    dsl.update(REGISTERS)
        .set(REGISTERS.ETAG, DSL.coalesce(REGISTERS.ETAG, 0).add(1))
        .where(getRegisterCondition(productInstanceId))
        .and(REGISTERS.MAIN_REGISTER_ID.isNull())
        .execute();
  }
}
