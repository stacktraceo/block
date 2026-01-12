package ru.vtb.rtls.ppsa.block.service.api.repository.jooq;

import org.jooq.DSLContext;
import org.jooq.TableField;
import org.jooq.impl.DSL;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;
import ru.vtb.rtls.ppsa.api.generator.repository.AbstractBaseRepository;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;
import ru.vtb.rtls.ppsa.block.service.api.repository.OperationsRepository;
import ru.vtb.rtls.ppsa.dbmodel.config.JooqMasterProperties;
import ru.vtb.rtls.ppsa.dbmodel.enums.OperationStatus;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.OperationsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.records.OperationsRecord;

import java.sql.Date;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static ru.vtb.rtls.ppsa.generated.jooq.Tables.OPERATIONS;

@Repository
public class JooqOperationsRepository
    extends AbstractBaseRepository<OperationsEntity, UUID, OperationsRecord>
    implements OperationsRepository {

  private final TimeService timeService;

  public JooqOperationsRepository(JooqMasterProperties prop, @Qualifier("dslContext") DSLContext dsl, TimeService timeService) {
    super(prop.getBatchSize(), OperationsEntity.class, OPERATIONS, dsl, OperationsEntity::getId);
    this.timeService = timeService;
  }

  @Override
  protected TableField<OperationsRecord, UUID> getIdField() {
    return OPERATIONS.ID;
  }

  public Instant findLatestOperationWithStatus(UUID prodInstId, OperationStatus operationStatus) {
    Date date =  dsl.select(DSL.max(OPERATIONS.OPERATION_DATE))
            .from(OPERATIONS)
            .where(OPERATIONS.PRODUCT_INSTANCE_ID.eq(prodInstId))
            .and(OPERATIONS.STATUS.eq(operationStatus))
            .fetchOne(0, Date.class);
    if (date == null) {
      return null;
    }
    return timeService.toInstant(date.toLocalDate());
  }

  public Optional<OperationsEntity> findById(UUID id) {
    return dsl.selectFrom(OPERATIONS)
            .where(OPERATIONS.ID.eq(id))
            .fetchOptionalInto(OperationsEntity.class);
  }
}
