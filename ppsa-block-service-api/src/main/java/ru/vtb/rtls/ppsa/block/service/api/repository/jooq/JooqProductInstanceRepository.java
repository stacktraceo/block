package ru.vtb.rtls.ppsa.block.service.api.repository.jooq;

import org.jooq.DSLContext;
import org.jooq.TableField;
import org.jooq.impl.DSL;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;
import ru.vtb.rtls.ppsa.api.generator.repository.AbstractBaseRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.ProductInstanceRepository;
import ru.vtb.rtls.ppsa.dbmodel.config.JooqMasterProperties;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.records.ProductInstanceRecord;

import java.util.Optional;
import java.util.UUID;

import static ru.vtb.rtls.ppsa.generated.jooq.Tables.PRODUCT_INSTANCE;

@Repository
public class JooqProductInstanceRepository
    extends AbstractBaseRepository<ProductInstanceEntity, UUID, ProductInstanceRecord>
    implements ProductInstanceRepository {

  public JooqProductInstanceRepository(JooqMasterProperties prop, @Qualifier("dslContext") DSLContext dsl) {
    super(prop.getBatchSize(), ProductInstanceEntity.class, PRODUCT_INSTANCE, dsl, ProductInstanceEntity::getId);
  }

  @Override
  protected TableField<ProductInstanceRecord, UUID> getIdField() {
    return PRODUCT_INSTANCE.ID;
  }

  @Override
  public Optional<ProductInstanceEntity> findByIdWithLock(UUID productId) {
    return dsl.selectFrom(PRODUCT_INSTANCE)
        .where(PRODUCT_INSTANCE.ID.eq(productId))
        .forUpdate()
        .of(PRODUCT_INSTANCE)
        .wait(0)
        .fetchOptionalInto(ProductInstanceEntity.class);
  }

  public void incrementProductEtag(UUID productInstanceId) {
    dsl.update(PRODUCT_INSTANCE)
        .set(PRODUCT_INSTANCE.ETAG, DSL.coalesce(PRODUCT_INSTANCE.ETAG, 0).add(1))
        .where(PRODUCT_INSTANCE.ID.eq(productInstanceId))
        .execute();
  }

}
