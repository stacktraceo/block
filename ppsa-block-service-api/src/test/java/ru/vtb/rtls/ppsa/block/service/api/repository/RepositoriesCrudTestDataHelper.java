package ru.vtb.rtls.ppsa.block.service.api.repository;

import org.instancio.Instancio;
import org.mockito.internal.util.Supplier;
import ru.vtb.rtls.ppsa.dbmodel.enums.BalanceTypeValues;
import ru.vtb.rtls.ppsa.dbmodel.enums.BlockType;
import ru.vtb.rtls.ppsa.dbmodel.enums.ConditionStatus;
import ru.vtb.rtls.ppsa.dbmodel.enums.OperationStatus;
import ru.vtb.rtls.ppsa.dbmodel.enums.RegisterStatus;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.OperationsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceBlocksEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceConditionsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceFlagsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegisterValuesEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegistersEntity;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.instancio.Select.field;

@SuppressWarnings("java:S3008")
public class RepositoriesCrudTestDataHelper {

  public static final Clock CLOCK = Clock.fixed(Instant.parse("2024-05-05T10:00:00.00Z"), ZoneId.of("Europe/Moscow"));

  public static Supplier<OperationsEntity> OPERATIONS_ENTITY = () ->
      Instancio.of(OperationsEntity.class)
          .set(field("k1"), BigDecimal.valueOf(1.0))
          .set(field("k2"), BigDecimal.valueOf(1.0))
          .set(field("k3"), BigDecimal.valueOf(1.0))
          .set(field("kvd"), "k")
          .set(field("status"), OperationStatus.EXECUTED)
          .set(field("productInstanceId"), UUID.randomUUID())
          .create();
  public static Supplier<RegisterValuesEntity> REGISTER_VALUES_ENTITY = () ->
      Instancio.of(RegisterValuesEntity.class)
          .set(field("calculationTime"), Instant.now())
          .create();

  public static Supplier<ProductInstanceEntity> PRODUCT_INSTANCE_ENTITY = () ->
      Instancio.of(ProductInstanceEntity.class)
              .set(field("entityVersion"), 1)
          .set(field("effectiveDate"), null)
          .set(field("revocationTime"), null)
          .create();

  public static Supplier<ProductInstanceBlocksEntity> PRODUCT_INSTANCE_BLOCK_ENTITY = () ->
      Instancio.of(ProductInstanceBlocksEntity.class)
              .set(field("entityVersion"), 1)
          .set(field("k1"), BigDecimal.valueOf(1.0))
          .set(field("k2"), BigDecimal.valueOf(1.0))
          .set(field("k3"), BigDecimal.valueOf(1.0))
          .set(field("dictCurrencyValue"), "RUB")
          .set(field("blockType"), BlockType.ARREST_ID)
          .set(field("status"), "STATUS")
          .create();

  public static Supplier<ProductInstanceFlagsEntity> PRODUCT_INSTANCE_FLAGS_ENTITY = () ->
      Instancio.of(ProductInstanceFlagsEntity.class)
          .set(field(ProductInstanceFlagsEntity::getProductInstanceId), UUID.fromString("5b3f2152-55d8-3b0a-af00-25b3c8e1f112"))
          .create();

  public static Supplier<RegistersEntity> REGISTERS_ENTITY = () ->
      Instancio.of(RegistersEntity.class)
              .set(field("entityVersion"), 1)
          .set(field("subRegisterType"), null)
          .set(field("mainRegisterId"), null)
          .set(field("endDate"), null)
          .set(field("status"), RegisterStatus.ACTIVE)
          .create();

  public static Supplier<ProductInstanceConditionsEntity> CONDITION_ENTITY = () ->
      Instancio.of(ProductInstanceConditionsEntity.class)
          .set(field("startDate"), Instant.now(CLOCK).truncatedTo(ChronoUnit.MILLIS))
          .set(field("updateTime"), Instant.now(CLOCK).truncatedTo(ChronoUnit.MILLIS))
          .set(field("endDate"), null)
          .set(field("status"), ConditionStatus.CREATED)
          .create();

  public static OperationsEntity getOperationEntity(UUID productInstanceId, LocalDate date) {
    OperationsEntity operationsEntity = OPERATIONS_ENTITY.get();
    operationsEntity.setProductInstanceId(productInstanceId);
    operationsEntity.setOperationDate(date);
    return operationsEntity;
  }

  public static ProductInstanceBlocksEntity getProductInstanceBlocksEntity(UUID productInstanceId) {
    ProductInstanceBlocksEntity productInstanceBlocksEntity = PRODUCT_INSTANCE_BLOCK_ENTITY.get();
    productInstanceBlocksEntity.setProductInstanceId(productInstanceId);
    return productInstanceBlocksEntity;
  }

  public static ProductInstanceBlocksEntity getProductInstanceBlocksEntityWithBlockGuid(String blockGuid) {
    ProductInstanceBlocksEntity productInstanceBlocksEntity = PRODUCT_INSTANCE_BLOCK_ENTITY.get();
    productInstanceBlocksEntity.setBlockGuid(blockGuid);
    return productInstanceBlocksEntity;
  }

  public static RegisterValuesEntity getRegisterValuesEntity(UUID productInstanceId, UUID registerId) {
    RegisterValuesEntity registerValuesEntity = REGISTER_VALUES_ENTITY.get();
    registerValuesEntity.setProductInstanceId(productInstanceId);
    registerValuesEntity.setRegisterId(registerId);
    registerValuesEntity.setType(BalanceTypeValues.AVAILABLE);
    return registerValuesEntity;
  }

  public static RegistersEntity getRegistersEntity(UUID productInstanceId) {
    RegistersEntity registersEntity = REGISTERS_ENTITY.get();
    registersEntity.setProductInstanceId(productInstanceId);
    return registersEntity;
  }

  public static ProductInstanceConditionsEntity getConditionEntity(UUID productInstanceId) {
    ProductInstanceConditionsEntity conditionEntity = CONDITION_ENTITY.get();
    conditionEntity.setProductInstanceId(productInstanceId);
    return conditionEntity;
  }

}
