package ru.vtb.rtls.ppsa.block.service.api.repository.jooq;

import org.jooq.DSLContext;
import org.jooq.TableField;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;
import ru.vtb.rtls.ppsa.api.generator.repository.AbstractBaseRepository;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;
import ru.vtb.rtls.ppsa.block.service.api.repository.RegisterValueRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.projection.BalanceProjection;
import ru.vtb.rtls.ppsa.dbmodel.config.JooqMasterProperties;
import ru.vtb.rtls.ppsa.dbmodel.enums.BalanceTypeValues;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegisterValuesEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.records.RegisterValuesRecord;

import java.util.Optional;
import java.util.UUID;

import static ru.vtb.rtls.ppsa.generated.jooq.Tables.REGISTERS;
import static ru.vtb.rtls.ppsa.generated.jooq.Tables.REGISTER_VALUES;

@Repository
public class JooqRegisterValueRepository
    extends AbstractBaseRepository<RegisterValuesEntity, UUID, RegisterValuesRecord>
    implements RegisterValueRepository {

  private final TimeService timeService;

  public JooqRegisterValueRepository(JooqMasterProperties prop, @Qualifier("dslContext") DSLContext dsl,
                                     TimeService timeService) {
    super(prop.getBatchSize(), RegisterValuesEntity.class, REGISTER_VALUES, dsl, RegisterValuesEntity::getId);
    this.timeService = timeService;
  }

  @Override
  protected TableField<RegisterValuesRecord, UUID> getIdField() {
    return REGISTER_VALUES.ID;
  }

  public Optional<BalanceProjection> findLatestMainRegisterBalanceByType(UUID prodInstId, String balanceType) {
    return dsl.select(
                    REGISTER_VALUES.ID,
                    REGISTER_VALUES.PRODUCT_INSTANCE_ID.as("productId"),
                    REGISTER_VALUES.VALUE,
                    REGISTER_VALUES.LAST_OPERATION_ID.as("lastOperationId")
            )
            .from(REGISTER_VALUES)
            .join(REGISTERS)
            .on(REGISTERS.ID.eq(REGISTER_VALUES.REGISTER_ID)
                    .and(REGISTERS.MAIN_REGISTER_ID.isNull())
                    .and(REGISTERS.PRODUCT_INSTANCE_ID.eq(prodInstId)))
            .where(REGISTER_VALUES.TYPE.eq(BalanceTypeValues.valueOf(balanceType)))
            .orderBy(REGISTER_VALUES.CALCULATION_TIME.desc())
            .limit(1)
            .fetchOptionalInto(BalanceProjection.class);
  }

  public RegisterValuesEntity findByRegisterIdAndBusinessDayNow(UUID registerId, BalanceTypeValues type) {
    if (registerId == null) {
      return null;
    }
    return dsl.selectFrom(REGISTER_VALUES)
        .where(REGISTER_VALUES.REGISTER_ID.eq(registerId))
        .and(REGISTER_VALUES.BUSINESS_DAY.eq(timeService.getCurrentDate()))
        .and(REGISTER_VALUES.TYPE.eq(type))
        .fetchOneInto(RegisterValuesEntity.class);
  }

  public RegisterValuesEntity findByRegisterIdAndLastBusiness(UUID registerId) {
    if (registerId == null) {
      return null;
    }
    return dsl.selectFrom(REGISTER_VALUES)
        .where(REGISTER_VALUES.REGISTER_ID.eq(registerId))
        .and(REGISTER_VALUES.TYPE.eq(BalanceTypeValues.CURRENT))
        .orderBy(REGISTER_VALUES.BUSINESS_DAY.desc(), REGISTER_VALUES.CALCULATION_TIME.desc())
        .limit(1)
        .fetchOneInto(RegisterValuesEntity.class);
  }
}
