package ru.vtb.rtls.ppsa.block.service.api.repository.jooq;

import org.jooq.DSLContext;
import org.jooq.TableField;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;
import ru.vtb.rtls.ppsa.api.generator.repository.AbstractBaseRepository;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;
import ru.vtb.rtls.ppsa.block.service.api.repository.ProductInstanceConditionsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.projection.ProductInstanceConditionProjection;
import ru.vtb.rtls.ppsa.dbmodel.config.JooqMasterProperties;
import ru.vtb.rtls.ppsa.dbmodel.enums.ConditionType;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceConditionsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.records.ProductInstanceConditionsRecord;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static ru.vtb.rtls.ppsa.generated.jooq.Tables.PRODUCT_INSTANCE_CONDITIONS;
import static ru.vtb.rtls.ppsa.generated.jooq.Tables.PRODUCT_INSTANCE_FLAGS;

@Repository
public class JooqProductInstanceConditionsRepository
    extends AbstractBaseRepository<ProductInstanceConditionsEntity, UUID, ProductInstanceConditionsRecord>
    implements ProductInstanceConditionsRepository {

  private final TimeService timeService;

  public JooqProductInstanceConditionsRepository(JooqMasterProperties prop, @Qualifier("dslContext") DSLContext dsl,
                                                 TimeService timeService) {
    super(prop.getBatchSize(),
        ProductInstanceConditionsEntity.class,
        PRODUCT_INSTANCE_CONDITIONS,
        dsl,
        ProductInstanceConditionsEntity::getId);
    this.timeService = timeService;
  }

  @Override
  protected TableField<ProductInstanceConditionsRecord, UUID> getIdField() {
    return PRODUCT_INSTANCE_CONDITIONS.ID;
  }

  @Override
  public boolean updateEndDateByProductAndConditionType(UUID productInstanceId, ConditionType conditionType,
                                                        Instant endTime) {
    int updatedRows = dsl.update(PRODUCT_INSTANCE_CONDITIONS)
        .set(PRODUCT_INSTANCE_CONDITIONS.END_DATE, endTime)
        .set(PRODUCT_INSTANCE_CONDITIONS.UPDATE_TIME, timeService.getCurrentInstant())
        .where(PRODUCT_INSTANCE_CONDITIONS.PRODUCT_INSTANCE_ID.eq(productInstanceId)
            .and(PRODUCT_INSTANCE_CONDITIONS.TYPE.eq(conditionType))
            .and(PRODUCT_INSTANCE_CONDITIONS.END_DATE.isNull()))
        .execute();
    return updatedRows > 0;
  }

  @Override
  public Optional<ProductInstanceConditionProjection> findLastProjByProductAndConditionType(
      UUID productInstanceId, ConditionType conditionType) {
    return dsl.select(PRODUCT_INSTANCE_CONDITIONS.ID, PRODUCT_INSTANCE_CONDITIONS.PRODUCT_INSTANCE_ID)
        .distinctOn(PRODUCT_INSTANCE_CONDITIONS.PRODUCT_INSTANCE_ID)
        .where(PRODUCT_INSTANCE_FLAGS.PRODUCT_INSTANCE_ID.eq(productInstanceId)
            .and(PRODUCT_INSTANCE_CONDITIONS.TYPE.eq(conditionType)))
        .orderBy(PRODUCT_INSTANCE_CONDITIONS.PRODUCT_INSTANCE_ID, PRODUCT_INSTANCE_CONDITIONS.START_DATE.desc())
        .fetchOptionalInto(ProductInstanceConditionProjection.class);
  }
}
