package ru.vtb.rtls.ppsa.block.service.api.repository.jooq;

import org.jooq.DSLContext;
import org.jooq.TableField;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;
import ru.vtb.rtls.ppsa.api.generator.repository.AbstractBaseRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.RegistersValueRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.projection.BalanceProjection;
import ru.vtb.rtls.ppsa.dbmodel.config.JooqMasterProperties;
import ru.vtb.rtls.ppsa.dbmodel.enums.BalanceTypeValues;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegisterValuesEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.records.RegisterValuesRecord;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.jooq.impl.DSL.exists;
import static ru.vtb.rtls.ppsa.generated.jooq.Tables.REGISTERS;
import static ru.vtb.rtls.ppsa.generated.jooq.Tables.REGISTER_VALUES;

@Repository
public class JooqRegistersValueRepository
    extends AbstractBaseRepository<RegisterValuesEntity, UUID, RegisterValuesRecord>
    implements RegistersValueRepository {

  public JooqRegistersValueRepository(JooqMasterProperties prop, @Qualifier("dslContext") DSLContext dsl) {
    super(prop.getBatchSize(), RegisterValuesEntity.class, REGISTER_VALUES, dsl, RegisterValuesEntity::getId);
  }

  @Override
  protected TableField<RegisterValuesRecord, UUID> getIdField() {
    return REGISTER_VALUES.ID;
  }

  private static final String READ_LATEST_MAIN_REG_BALANCE_SQL = """
              SELECT DISTINCT ON (prb.type)
                prb.id,
                prb.product_instance_id as productId,
                prb.value
              FROM register_values prb
              WHERE prb.product_instance_id = ?
                AND prb.type = ?
                AND EXISTS (
                  SELECT 1
                  FROM registers ppir
                  WHERE ppir.id = prb.register_id
                    AND ppir.product_instance_id = ?
                    AND ppir.main_register_id IS NULL
                )
              ORDER BY prb.type, prb.calculation_time DESC
          """;

  public Optional<BalanceProjection> findLatestMainRegisterBalanceByType(UUID prodInstId, String balanceType) {
    return dsl.fetchOptional(READ_LATEST_MAIN_REG_BALANCE_SQL, prodInstId, balanceType, prodInstId)
        .map(record -> record.into(BalanceProjection.class));
  }

  public RegisterValuesEntity findByRegisterIdAndBusinessDayNow(UUID registerId) {
    if (registerId == null) {
      return null;
    }
    return dsl.selectFrom(REGISTER_VALUES)
            .where(REGISTER_VALUES.REGISTER_ID.eq(registerId))
            .and(REGISTER_VALUES.BUSINESS_DAY.eq(LocalDate.now()))
            .and(REGISTER_VALUES.TYPE.eq(BalanceTypeValues.AVAILABLE))
            .fetchOneInto(RegisterValuesEntity.class);
  }

  public void updateByProductInstanceId(UUID productInstanceId, BigDecimal amount) {
    dsl.update(REGISTER_VALUES)
            .set(REGISTER_VALUES.VALUE, amount)
            .where(REGISTER_VALUES.PRODUCT_INSTANCE_ID.eq(productInstanceId))
            .and(REGISTER_VALUES.TYPE.eq(BalanceTypeValues.AVAILABLE))
            .and(exists(
                    dsl.selectOne()
                            .from(REGISTERS)
                            .where(REGISTERS.ID.eq(REGISTER_VALUES.REGISTER_ID))
                            .and(REGISTERS.MAIN_REGISTER_ID.isNull())
            ))
            .execute();
  }
}
