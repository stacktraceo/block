package ru.vtb.rtls.ppsa.block.service.api.repository.jooq;

import org.jooq.DSLContext;
import org.jooq.TableField;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;
import ru.vtb.rtls.ppsa.api.generator.repository.AbstractBaseRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.ProductInstanceBlockFlagsRepository;
import ru.vtb.rtls.ppsa.dbmodel.config.JooqMasterProperties;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceFlagsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.records.ProductInstanceFlagsRecord;

import java.math.BigDecimal;
import java.util.UUID;

import static ru.vtb.rtls.ppsa.generated.jooq.Tables.PRODUCT_INSTANCE_FLAGS;

@Repository
public class JooqProductInstanceBlockFlagsRepository
    extends AbstractBaseRepository<ProductInstanceFlagsEntity, UUID, ProductInstanceFlagsRecord>
    implements ProductInstanceBlockFlagsRepository {

  public JooqProductInstanceBlockFlagsRepository(JooqMasterProperties prop, @Qualifier("dslContext") DSLContext dsl) {
    super(prop.getBatchSize(), ProductInstanceFlagsEntity.class, PRODUCT_INSTANCE_FLAGS, dsl, ProductInstanceFlagsEntity::getId);
  }

  @Override
  protected TableField<ProductInstanceFlagsRecord, UUID> getIdField() {
    return PRODUCT_INSTANCE_FLAGS.ID;
  }

  public ProductInstanceFlagsEntity getByProductInstanceId(UUID productInstanceId) {
    if (productInstanceId == null) {
      return null;
    }
    return dsl.selectFrom(PRODUCT_INSTANCE_FLAGS)
            .where(PRODUCT_INSTANCE_FLAGS.PRODUCT_INSTANCE_ID
            .eq(productInstanceId)).fetchOneInto(ProductInstanceFlagsEntity.class);
  }

  public void incrementHasLockById(UUID instancesFlagId) {
    dsl.update(PRODUCT_INSTANCE_FLAGS)
            .set(PRODUCT_INSTANCE_FLAGS.HAS_LOCK, PRODUCT_INSTANCE_FLAGS.HAS_LOCK.add(1))
            .where(PRODUCT_INSTANCE_FLAGS.ID.eq(instancesFlagId))
            .execute();
  }

  public BigDecimal getHeldBalance(UUID productInstanceId) {
    if (productInstanceId == null) {
      return null;
    }
    return dsl.selectFrom(PRODUCT_INSTANCE_FLAGS)
            .where(PRODUCT_INSTANCE_FLAGS.PRODUCT_INSTANCE_ID
                    .eq(productInstanceId)).fetchOne(PRODUCT_INSTANCE_FLAGS.HELD_BALANCE);
  }
}
