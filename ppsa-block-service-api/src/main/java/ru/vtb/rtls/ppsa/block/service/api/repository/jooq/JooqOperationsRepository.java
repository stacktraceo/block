package ru.vtb.rtls.ppsa.block.service.api.repository.jooq;

import org.jooq.DSLContext;
import org.jooq.TableField;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;
import ru.vtb.rtls.ppsa.api.generator.repository.AbstractBaseRepository;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;
import ru.vtb.rtls.ppsa.block.service.api.repository.OperationsRepository;
import ru.vtb.rtls.ppsa.dbmodel.config.JooqMasterProperties;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.OperationsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.records.OperationsRecord;

import java.sql.Date;
import java.time.Instant;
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

  private static final String READ_LATEST_OPERATION_WITH_STATUS = """
          SELECT DISTINCT ON (o.product_instance_id)
                 o.operation_date
          FROM operations o
          WHERE o.product_instance_id = ?
            AND o.status = ?
          ORDER BY o.product_instance_id, o.operation_date DESC
          """;

  public Instant findLatestOperationWithStatus(UUID prodInstId, String operationStatus) {
    Date date = (Date) dsl.fetchValue(READ_LATEST_OPERATION_WITH_STATUS,
        prodInstId, operationStatus, Date.class);
    if (date == null) {
      return null;
    }
    return timeService.toInstant(date.toLocalDate());
  }
}
