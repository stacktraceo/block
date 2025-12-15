package ru.vtb.rtls.ppsa.block.service.api.repository.jooq;

import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.jooq.TableField;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;
import ru.vtb.rtls.ppsa.api.generator.repository.AbstractBaseRepository;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;
import ru.vtb.rtls.ppsa.block.service.api.repository.ProductInstanceConditionsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.projection.ProductInstanceConditionProjection;
import ru.vtb.rtls.ppsa.dbmodel.config.JooqMasterProperties;
import ru.vtb.rtls.ppsa.dbmodel.enums.ConditionStatus;
import ru.vtb.rtls.ppsa.dbmodel.enums.ConditionType;
import ru.vtb.rtls.ppsa.generated.jooq.tables.ProductInstanceConditions;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceConditionsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.records.ProductInstanceConditionsRecord;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static ru.vtb.rtls.ppsa.generated.jooq.Tables.PRODUCT_INSTANCE_CONDITIONS;

@Slf4j
@Repository
public class JooqProductInstanceConditionsRepository
    extends AbstractBaseRepository<ProductInstanceConditionsEntity, UUID, ProductInstanceConditionsRecord>
    implements ProductInstanceConditionsRepository {

  private static final ProductInstanceConditions THIS_TABLE = PRODUCT_INSTANCE_CONDITIONS;

  private final TimeService timeService;

  public JooqProductInstanceConditionsRepository(JooqMasterProperties prop, @Qualifier("dslContext") DSLContext dsl,
                                                 TimeService timeService) {
    super(prop.getBatchSize(),
        ProductInstanceConditionsEntity.class,
        THIS_TABLE,
        dsl,
        ProductInstanceConditionsEntity::getId);
    this.timeService = timeService;
  }

  @Override
  protected TableField<ProductInstanceConditionsRecord, UUID> getIdField() {
    return THIS_TABLE.ID;
  }

  @Override
  public int countByProductAndConditionType(UUID productInstanceId, ConditionType conditionType) {
    return dsl.fetchCount(
        dsl.selectFrom(THIS_TABLE)
            .where(THIS_TABLE.PRODUCT_INSTANCE_ID.eq(productInstanceId)
                .and(THIS_TABLE.TYPE.eq(conditionType))
                .and(THIS_TABLE.END_DATE.isNull())));
  }

  @Override
  public void updateEndDateByProductAndConditionType(UUID productInstanceId, ConditionType conditionType,
                                                     Instant endTime) {
    dsl.update(THIS_TABLE)
        .set(THIS_TABLE.END_DATE, endTime)
        .set(THIS_TABLE.UPDATE_TIME, timeService.getCurrentInstant())
        .where(THIS_TABLE.PRODUCT_INSTANCE_ID.eq(productInstanceId)
            .and(THIS_TABLE.TYPE.eq(conditionType))
            .and(THIS_TABLE.END_DATE.isNull()))
        .execute();
  }

  @Override
  public Optional<ProductInstanceConditionProjection> findLastProjByProductAndConditionType(
      UUID productInstanceId, ConditionType conditionType) {
    return dsl.select(THIS_TABLE.ID, THIS_TABLE.PRODUCT_INSTANCE_ID, THIS_TABLE.STATUS)
        .distinctOn(THIS_TABLE.PRODUCT_INSTANCE_ID)
        .from(THIS_TABLE)
        .where(THIS_TABLE.PRODUCT_INSTANCE_ID.eq(productInstanceId)
            .and(THIS_TABLE.TYPE.eq(conditionType)))
        .orderBy(THIS_TABLE.PRODUCT_INSTANCE_ID, THIS_TABLE.START_DATE.desc())
        .fetchOptionalInto(ProductInstanceConditionProjection.class);
  }

  @Override
  public void updateStatusById(UUID conditionId, ConditionStatus status) {
    dsl.update(THIS_TABLE)
        .set(THIS_TABLE.STATUS, status)
        .set(THIS_TABLE.UPDATE_TIME, timeService.getCurrentInstant())
        .where(THIS_TABLE.ID.eq(conditionId))
        .execute();
  }

  @Override
  public Optional<ProductInstanceConditionProjection> findByProjById(UUID conditionId) {
    return dsl.select(THIS_TABLE.ID, THIS_TABLE.PRODUCT_INSTANCE_ID, THIS_TABLE.STATUS)
        .from(THIS_TABLE)
        .where(THIS_TABLE.ID.eq(conditionId))
        .fetchOptionalInto(ProductInstanceConditionProjection.class);
  }

  @Override
  public boolean existsByProductAndMessageId(UUID productInstanceId, UUID messageId) {
    return dsl.fetchExists(
        dsl.select(THIS_TABLE.ID)
            .from(THIS_TABLE)
            .where(THIS_TABLE.PRODUCT_INSTANCE_ID.eq(productInstanceId)
                .and(THIS_TABLE.MESSAGE_ID.eq(messageId))));
  }
}
