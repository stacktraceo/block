package ru.vtb.rtls.ppsa.block.service.api.repository.jooq;

import org.jooq.DSLContext;
import org.jooq.TableField;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;
import ru.vtb.rtls.ppsa.api.generator.repository.AbstractBaseRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.ProductInstanceBlockRepository;
import ru.vtb.rtls.ppsa.dbmodel.config.JooqMasterProperties;
import ru.vtb.rtls.ppsa.dbmodel.enums.BlockType;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceBlocksEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.records.ProductInstanceBlocksRecord;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static ru.vtb.rtls.ppsa.generated.jooq.Tables.PRODUCT_INSTANCE_BLOCKS;

@Repository
public class JooqProductInstanceBlockRepository
    extends AbstractBaseRepository<ProductInstanceBlocksEntity, UUID, ProductInstanceBlocksRecord>
    implements ProductInstanceBlockRepository {

  public JooqProductInstanceBlockRepository(JooqMasterProperties prop, @Qualifier("dslContext") DSLContext dsl) {
    super(prop.getBatchSize(), ProductInstanceBlocksEntity.class, PRODUCT_INSTANCE_BLOCKS, dsl, ProductInstanceBlocksEntity::getId);
  }

  @Override
  protected TableField<ProductInstanceBlocksRecord, UUID> getIdField() {
    return PRODUCT_INSTANCE_BLOCKS.ID;
  }

  public boolean existsByBlockGuid(String blockGuid) {
    if (blockGuid == null) {
      return false;
    }
    return dsl.fetchExists(PRODUCT_INSTANCE_BLOCKS, PRODUCT_INSTANCE_BLOCKS.BLOCK_GUID.eq(blockGuid));
  }

  public List<ProductInstanceBlocksEntity> findAllByProductInstanceIdAndBlockTypeAndStatus(
      UUID productInstanceId,
      BlockType blockTypeCode,
      String statusCode
  ) {
    return dsl.selectFrom(PRODUCT_INSTANCE_BLOCKS)
        .where(PRODUCT_INSTANCE_BLOCKS.PRODUCT_INSTANCE_ID.eq(productInstanceId))
        .and(PRODUCT_INSTANCE_BLOCKS.BLOCK_TYPE.eq(blockTypeCode))
        .and(PRODUCT_INSTANCE_BLOCKS.STATUS.eq(statusCode))
        .fetchInto(ProductInstanceBlocksEntity.class);
  }

  public void updateById(UUID instanceBlockId, String newStatus, Instant endDate, Instant changeDate) {
    dsl.update(PRODUCT_INSTANCE_BLOCKS)
        .set(PRODUCT_INSTANCE_BLOCKS.STATUS, newStatus)
        .set(PRODUCT_INSTANCE_BLOCKS.END_DATE, endDate)
        .set(PRODUCT_INSTANCE_BLOCKS.CHANGE_DATE, changeDate)
        .where(PRODUCT_INSTANCE_BLOCKS.ID.eq(instanceBlockId))
        .execute();
  }

  public boolean existsByProductInstanceIdAndBlockTypeAndStatus(UUID productInstanceId,
                                                                BlockType blockType,
                                                                String status) {
    return dsl.fetchExists(
        PRODUCT_INSTANCE_BLOCKS,
        PRODUCT_INSTANCE_BLOCKS.PRODUCT_INSTANCE_ID.eq(productInstanceId)
            .and(PRODUCT_INSTANCE_BLOCKS.BLOCK_TYPE.eq(blockType))
            .and(PRODUCT_INSTANCE_BLOCKS.STATUS.eq(status))
    );
  }

  public List<ProductInstanceBlocksEntity> findAllByProductId(UUID productInstanceId) {
    return dsl.selectFrom(PRODUCT_INSTANCE_BLOCKS)
            .where(PRODUCT_INSTANCE_BLOCKS.PRODUCT_INSTANCE_ID.eq(productInstanceId))
            .fetchInto(ProductInstanceBlocksEntity.class);
  }

  public List<ProductInstanceBlocksEntity> findByBlockGuid(String blockGuid) {
    if (blockGuid == null) {
      return List.of();
    }
    return dsl.selectFrom(PRODUCT_INSTANCE_BLOCKS)
        .where(PRODUCT_INSTANCE_BLOCKS.BLOCK_GUID.eq(blockGuid))
        .fetchInto(ProductInstanceBlocksEntity.class);
  }

  public ProductInstanceBlocksEntity findMostRecentBlockByBlockGuid(String blockGuid) {
    if (blockGuid == null) {
      return null;
    }
    return dsl.selectFrom(PRODUCT_INSTANCE_BLOCKS)
        .where(PRODUCT_INSTANCE_BLOCKS.BLOCK_GUID.eq((blockGuid)))
        .orderBy(PRODUCT_INSTANCE_BLOCKS.START_DATE.desc()).limit(1).fetchOneInto(ProductInstanceBlocksEntity.class);
  }
}
