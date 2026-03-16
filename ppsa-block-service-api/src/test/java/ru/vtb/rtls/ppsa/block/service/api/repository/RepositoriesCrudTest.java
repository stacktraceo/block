package ru.vtb.rtls.ppsa.block.service.api.repository;

import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import ru.vtb.omni.audit.core.properties.AuditMsProperties;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;
import ru.vtb.rtls.ppsa.block.service.api.configuration.BaseApplicationTest;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqOperationsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockFlagsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqRegisterValueRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqRegistersRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.projection.BalanceProjection;
import ru.vtb.rtls.ppsa.block.service.api.service.BlockingProcessingService;
import ru.vtb.rtls.ppsa.block.service.api.service.BlockingService;
import ru.vtb.rtls.ppsa.block.service.api.service.CreateProductDbService;
import ru.vtb.rtls.ppsa.block.service.api.service.EventBuilderService;
import ru.vtb.rtls.ppsa.block.service.api.service.dkkfm.DkkfmBlockingService;
import ru.vtb.rtls.ppsa.block.service.api.service.dkkfm.DkkfmBlockingServiceFacade;
import ru.vtb.rtls.ppsa.block.service.api.service.validator.BlockingRequestValidator;
import ru.vtb.rtls.ppsa.dbmodel.collector.CommonEntityCollectorFactory;
import ru.vtb.rtls.ppsa.dbmodel.enums.BalanceTypeValues;
import ru.vtb.rtls.ppsa.dbmodel.enums.BlockType;
import ru.vtb.rtls.ppsa.dbmodel.enums.OperationStatus;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.OperationsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceBlocksEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceConditionsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceFlagsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegisterValuesEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegistersEntity;
import ru.vtb.rtls.ppsa.observability.audit.aspect.SingleMessageAuditAspect;
import ru.vtb.rtls.ppsa.observability.audit.service.SingleMessageAuditService;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static ru.vtb.rtls.ppsa.block.service.api.repository.RepositoriesCrudTestDataHelper.CLOCK;
import static ru.vtb.rtls.ppsa.block.service.api.repository.RepositoriesCrudTestDataHelper.CONDITION_ENTITY;
import static ru.vtb.rtls.ppsa.block.service.api.repository.RepositoriesCrudTestDataHelper.OPERATIONS_ENTITY;
import static ru.vtb.rtls.ppsa.block.service.api.repository.RepositoriesCrudTestDataHelper.PRODUCT_INSTANCE_BLOCK_ENTITY;
import static ru.vtb.rtls.ppsa.block.service.api.repository.RepositoriesCrudTestDataHelper.PRODUCT_INSTANCE_ENTITY;
import static ru.vtb.rtls.ppsa.block.service.api.repository.RepositoriesCrudTestDataHelper.PRODUCT_INSTANCE_FLAGS_ENTITY;
import static ru.vtb.rtls.ppsa.block.service.api.repository.RepositoriesCrudTestDataHelper.REGISTERS_ENTITY;
import static ru.vtb.rtls.ppsa.block.service.api.repository.RepositoriesCrudTestDataHelper.REGISTER_VALUES_ENTITY;
import static ru.vtb.rtls.ppsa.block.service.api.repository.RepositoriesCrudTestDataHelper.getOperationEntity;
import static ru.vtb.rtls.ppsa.block.service.api.repository.RepositoriesCrudTestDataHelper.getProductInstanceBlocksEntity;
import static ru.vtb.rtls.ppsa.block.service.api.repository.RepositoriesCrudTestDataHelper.getProductInstanceBlocksEntityWithBlockGuid;
import static ru.vtb.rtls.ppsa.block.service.api.repository.RepositoriesCrudTestDataHelper.getRegisterValuesEntity;
import static ru.vtb.rtls.ppsa.block.service.api.repository.RepositoriesCrudTestDataHelper.getRegistersEntity;

@Transactional
public class RepositoriesCrudTest extends BaseApplicationTest {

  @Autowired
  private JooqProductInstanceRepository productInstanceRepository;
  @Autowired
  private JooqRegistersRepository registerRepository;
  @Autowired
  private JooqOperationsRepository operationsRepository;
  @Autowired
  private JooqRegisterValueRepository registersValueRepository;
  @Autowired
  private JooqProductInstanceBlockRepository productInstanceBlockRepository;
  @Autowired
  private JooqProductInstanceBlockFlagsRepository jooqProductInstanceBlockFlagsRepository;
  @Autowired
  private ProductInstanceConditionsRepository conditionsRepository;

  @Autowired
  private EntityManager entityManager;
  @Autowired
  private TransactionTemplate transactionTemplate;
  @Autowired
  private PlatformTransactionManager transactionManager;
  @Autowired
  private Clock clock;
  @Autowired
  private TimeService timeService;
  @Autowired
  private BlockingService blockingService;

  @MockitoBean
  private BlockingProcessingService blockingProcessingService;
  @Autowired
  private BlockingRequestValidator blockingRequestValidator;
  @MockitoBean
  private CreateProductDbService createProductDbService;
  @MockitoBean
  private DkkfmBlockingService ddkfmBlockingService;
  @MockitoBean
  private DkkfmBlockingServiceFacade dkkfmBlockingServiceFacade;
  @MockitoBean
  private AuditMsProperties auditMsProperties;
  @MockitoBean
  private SingleMessageAuditAspect singleMessageAuditAspect;
  @MockitoBean
  private SingleMessageAuditService singleMessageAuditService;
  @MockitoBean
  private EventBuilderService eventBuilderService;
  @MockitoBean
  private CommonEntityCollectorFactory commonEntityCollectorFactory;

  private Instant currentInstant;

  @BeforeEach
  void setUp() {
    currentInstant = Instant.now(Clock.system(ZoneId.of("Europe/Moscow"))).truncatedTo(ChronoUnit.SECONDS);
  }

  @Test
  void productInstanceRepositoryTest() {
    ProductInstanceEntity productInstance = PRODUCT_INSTANCE_ENTITY.get();
    UUID instanceId = productInstance.getId();

    ProductInstanceEntity saved = productInstanceRepository.save(productInstance);
    ProductInstanceEntity fetchedProductInstance = productInstanceRepository.findById(instanceId).orElseThrow();

    assertNotNull(saved);
    assertEquals(productInstance, fetchedProductInstance);
  }

  @Test
  void registersRepositoryTest() {
    RegistersEntity registers = REGISTERS_ENTITY.get();
    UUID productInstanceId = registers.getProductInstanceId();

    RegistersEntity saved = registerRepository.save(registers);
    RegistersEntity fetchedRegisters = registerRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(productInstanceId, true);

    assertNotNull(saved);
    assertEquals(registers, fetchedRegisters);
  }

  @Test
  void registersValuesRepositoryTest() {
    ProductInstanceEntity productInstance = PRODUCT_INSTANCE_ENTITY.get();
    UUID instanceId = productInstance.getId();

    productInstanceRepository.save(productInstance);

    RegistersEntity savedRegisters = registerRepository.save(getRegistersEntity(instanceId));

    RegisterValuesEntity registerValuesOne = getRegisterValuesEntity(instanceId, savedRegisters.getId());
    RegisterValuesEntity registerValuesTwo = getRegisterValuesEntity(instanceId, savedRegisters.getId());
    registerValuesTwo.setCalculationTime(registerValuesOne.getCalculationTime().plusMillis(20000));
    registersValueRepository.saveAll(List.of(registerValuesOne, registerValuesTwo));
    BalanceProjection balanceProjection =
        registersValueRepository.findLatestMainRegisterBalanceByType(instanceId, BalanceTypeValues.AVAILABLE.name())
            .orElse(null);

    assertNotNull(balanceProjection);

    assertEquals(registerValuesTwo.getValue(), balanceProjection.value());
    assertEquals(registerValuesTwo.getId(), balanceProjection.id());
    assertEquals(registerValuesTwo.getProductInstanceId(), balanceProjection.productId());
  }

  @Test
  public void testBlockExistsRepository() {
    ProductInstanceBlocksEntity productInstanceBlocksEntity = PRODUCT_INSTANCE_BLOCK_ENTITY.get();

    ProductInstanceBlocksEntity saved = productInstanceBlockRepository.save(productInstanceBlocksEntity);

    boolean blockExists = productInstanceBlockRepository.existsByBlockGuid(productInstanceBlocksEntity.getBlockGuid());

    assertNotNull(saved);
    assertEquals(productInstanceBlocksEntity, saved);
    assertTrue(blockExists);
  }

  @Test
  public void testBlockFindAllByProductInstanceIdAndBlockTypeAndStatus() {
    List<ProductInstanceBlocksEntity> productInstanceBlocksEntities = new ArrayList<>();
    UUID productInstanceId = UUID.randomUUID();
    for (int i = 0; i < 10; i++) {
      ProductInstanceBlocksEntity productInstanceBlocksEntity = getProductInstanceBlocksEntity(productInstanceId);
      productInstanceBlocksEntities.add(productInstanceBlocksEntity);
    }
    List<ProductInstanceBlocksEntity> saved = productInstanceBlockRepository.saveAll(productInstanceBlocksEntities);
    List<ProductInstanceBlocksEntity> found = productInstanceBlockRepository.findAllByProductInstanceIdAndBlockTypeAndStatus
        (productInstanceId, BlockType.ARREST_ID, "STATUS");

    assertNotNull(saved);
    assertEquals(saved.size(), found.size());
  }

  @Test
  public void testBlockUpdateById() {
    ProductInstanceBlocksEntity productInstanceBlocksEntity = PRODUCT_INSTANCE_BLOCK_ENTITY.get();

    ProductInstanceBlocksEntity saved = productInstanceBlockRepository.save(productInstanceBlocksEntity);
    Instant currentInstant = Instant.now(CLOCK);
    productInstanceBlockRepository.updateById(saved.getId(), "UPDATED_STATUS", currentInstant, currentInstant);
    ProductInstanceBlocksEntity updated = productInstanceBlockRepository.findById(saved.getId()).orElse(null);

    assertNotNull(updated);
    assertEquals("UPDATED_STATUS", updated.getStatus());
    assertEquals(currentInstant, updated.getEndDate());
  }

  @Test
  public void testBlockExistsByProductInstanceIdAndBlockTypeAndStatus() {
    ProductInstanceBlocksEntity productInstanceBlocksEntity = PRODUCT_INSTANCE_BLOCK_ENTITY.get();
    productInstanceBlockRepository.save(productInstanceBlocksEntity);

    boolean exists = productInstanceBlockRepository.existsByProductInstanceIdAndBlockTypeAndStatus(productInstanceBlocksEntity.getProductInstanceId(),BlockType.ARREST_ID , "STATUS");

    assertTrue(exists);
  }

  @Test
  public void testBlockFindByBlockGuid() {
    String blockGuid = String.valueOf(UUID.randomUUID());
    for (int i = 0; i < 10; i++) {
      ProductInstanceBlocksEntity productInstanceBlocksEntity = getProductInstanceBlocksEntityWithBlockGuid(blockGuid);
      productInstanceBlockRepository.save(productInstanceBlocksEntity);
    }

    List<ProductInstanceBlocksEntity> found = productInstanceBlockRepository.findByBlockGuid(String.valueOf(blockGuid));

    assertEquals(10, found.size());
  }

  @Test
  public void testBlockFindMostRecentBlockByBlockGuid() {
    String blockGuid = String.valueOf(UUID.randomUUID());
    ProductInstanceBlocksEntity one = getProductInstanceBlocksEntityWithBlockGuid(blockGuid);
    productInstanceBlockRepository.save(one);

    ProductInstanceBlocksEntity two = getProductInstanceBlocksEntityWithBlockGuid(blockGuid);
    two.setStartDate(one.getStartDate().plus(Duration.ofHours(1)));
    productInstanceBlockRepository.save(two);

    ProductInstanceBlocksEntity found = productInstanceBlockRepository.findMostRecentBlockByBlockGuid(two.getBlockGuid());

    assertEquals(two.getId(), found.getId());
  }

  @Test
  public void testBlockFlagsSaveAndFindByProductInstanceId() {
    ProductInstanceEntity productInstanceEntity = PRODUCT_INSTANCE_ENTITY.get();
    productInstanceRepository.save(productInstanceEntity);
    ProductInstanceFlagsEntity piFlagsEntity = PRODUCT_INSTANCE_FLAGS_ENTITY.get();
    piFlagsEntity.setProductInstanceId(productInstanceEntity.getId());
    ProductInstanceFlagsEntity saved = jooqProductInstanceBlockFlagsRepository.save(piFlagsEntity);

    assertNotNull(saved);
    assertEquals(saved.getId(), piFlagsEntity.getId());

    ProductInstanceFlagsEntity found = jooqProductInstanceBlockFlagsRepository.findByProduct(piFlagsEntity.getProductInstanceId());

    assertNotNull(found);
    assertEquals(saved.getId(), found.getId());
  }

  @Test
  public void testOperationFindLatestOperationWithStatus() {
    ProductInstanceEntity productInstance = PRODUCT_INSTANCE_ENTITY.get();
    productInstanceRepository.save(productInstance);

    OperationsEntity one = OPERATIONS_ENTITY.get();

    operationsRepository.save(one);
    assertNotNull(one);

    OperationsEntity two = getOperationEntity(productInstance.getId(), one.getOperationDate().plusDays(1));
    operationsRepository.save(two);
    assertNotNull(two);

    Instant found = operationsRepository.findLatestOperationWithStatus(productInstance.getId(), OperationStatus.EXECUTED);

    assertEquals(timeService.toInstant(two.getOperationDate()), found);
  }

  @Test
  public void testUpdateAmountRegisterValue() {
    RegistersEntity registersEntity = REGISTERS_ENTITY.get();
    registersEntity.setMainRegisterId(null);

    registerRepository.save(registersEntity);

    RegistersEntity subRegistersEntity = REGISTERS_ENTITY.get();
    subRegistersEntity.setMainRegisterId(registersEntity.getId());
    subRegistersEntity.setProductInstanceId(registersEntity.getProductInstanceId());

    registerRepository.save(subRegistersEntity);

    RegisterValuesEntity subRegisterValuesEntity = REGISTER_VALUES_ENTITY.get();
    subRegisterValuesEntity.setType(BalanceTypeValues.AVAILABLE);
    subRegisterValuesEntity.setRegisterId(subRegistersEntity.getId());
    subRegisterValuesEntity.setProductInstanceId(registersEntity.getProductInstanceId());
    registersValueRepository.save(subRegisterValuesEntity);

    RegisterValuesEntity registerValuesEntityAvailable = REGISTER_VALUES_ENTITY.get();
    registerValuesEntityAvailable.setType(BalanceTypeValues.AVAILABLE);
    registerValuesEntityAvailable.setRegisterId(registersEntity.getId());
    registerValuesEntityAvailable.setProductInstanceId(registersEntity.getProductInstanceId());
    registerValuesEntityAvailable.setBusinessDay(LocalDate.now());
    registersValueRepository.save(registerValuesEntityAvailable);

    RegisterValuesEntity registerValuesEntityCurrent = REGISTER_VALUES_ENTITY.get();
    registerValuesEntityCurrent.setType(BalanceTypeValues.CURRENT);
    registerValuesEntityCurrent.setRegisterId(registersEntity.getId());
    registerValuesEntityCurrent.setProductInstanceId(registersEntity.getProductInstanceId());
    registerValuesEntityCurrent.setBusinessDay(LocalDate.now());
    registersValueRepository.save(registerValuesEntityCurrent);

    UUID productId = registerValuesEntityAvailable.getProductInstanceId();
    BigDecimal updateAmount = BigDecimal.valueOf(100.00);

    blockingService.updateAvailableAmountForRegister(productId, updateAmount);

    Optional<RegisterValuesEntity> updateValue = registersValueRepository.findById(registerValuesEntityAvailable.getId());
    assertTrue(updateValue.isPresent());

    assertEquals(updateValue.get().getValue().setScale(2), updateAmount.setScale(2));
    assertNotEquals(subRegisterValuesEntity.getValue(), updateAmount);

    registerValuesEntityAvailable.setBusinessDay(registerValuesEntityAvailable.getBusinessDay().minusDays(1));

    blockingService.updateAvailableAmountForRegister(productId, updateAmount);

    RegisterValuesEntity createNewValue = registersValueRepository.findByRegisterIdAndBusinessDayNow(registersEntity.getId(), BalanceTypeValues.AVAILABLE);
    assertNotNull(createNewValue);

    assertEquals(createNewValue.getValue().setScale(2), updateAmount.setScale(2));
  }

  @Test
  public void testPessimisticLockingWorking() throws Exception {
    ProductInstanceEntity product = PRODUCT_INSTANCE_ENTITY.get();
    UUID productId = product.getId();

    transactionTemplate.execute(status -> {
      productInstanceRepository.save(product);
      entityManager.flush();
      return null;
    });

    CountDownLatch lockAcquired = new CountDownLatch(1);
    CountDownLatch releaseLock = new CountDownLatch(1);

    CompletableFuture<Void> firstTx = CompletableFuture.runAsync(() -> {
      transactionTemplate.execute(status -> {
        Optional<ProductInstanceEntity> locked = productInstanceRepository.findByIdWithLock(productId);
        assertFalse(locked.isPresent(), "First transaction should get the record with lock");
        System.out.println("First transaction acquired lock");
        lockAcquired.countDown();

        try {
          releaseLock.await(); // Держим блокировку
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
        }
        return null;
      });
    });

    assertTrue(lockAcquired.await(5, TimeUnit.SECONDS),
        "First transaction should acquire lock within 5 seconds");

    Thread.sleep(100);

    CompletableFuture<Optional<ProductInstanceEntity>> secondTx = CompletableFuture.supplyAsync(() -> transactionTemplate.execute(status -> {
      return productInstanceRepository.findByIdWithLock(productId);
    }));

    Optional<ProductInstanceEntity> secondResult = secondTx.get(3, TimeUnit.SECONDS);

    assertTrue(secondResult.isEmpty(),
        "With noWait(), second transaction should return Optional.empty() when lock is held by first transaction");

    releaseLock.countDown();

    firstTx.get(3, TimeUnit.SECONDS);

    Optional<ProductInstanceEntity> afterRelease = transactionTemplate.execute(status ->
        productInstanceRepository.findByIdWithLock(productId)
    );
    assertNotNull(afterRelease);
    assertTrue(afterRelease.isPresent(),
        "Should be able to get record with lock after first transaction releases it");
  }

  @Test
  public void conditionsRepositoryTest() {
    ProductInstanceEntity productInstance = PRODUCT_INSTANCE_ENTITY.get();
    UUID productInstanceId = productInstance.getId();

    ProductInstanceConditionsEntity conditionEntity = CONDITION_ENTITY.get();
    UUID conditionId = conditionEntity.getId();
    conditionEntity.setProductInstanceId(productInstanceId);

    productInstanceRepository.save(productInstance);
    ProductInstanceConditionsEntity saved = conditionsRepository.save(conditionEntity);
    ProductInstanceConditionsEntity fetched = conditionsRepository.findById(conditionId).orElseThrow();

    assertNotNull(saved);
    assertNotNull(fetched);

    Instant now = Instant.now(CLOCK).truncatedTo(ChronoUnit.MILLIS);
    conditionsRepository.updateEndDateByProductAndConditionType(productInstanceId, conditionEntity.getType(), now);

    ProductInstanceConditionsEntity updated = conditionsRepository.findById(conditionId).orElseThrow();
    assertNotNull(updated);
    assertEquals(now, updated.getEndDate());
  }

}
