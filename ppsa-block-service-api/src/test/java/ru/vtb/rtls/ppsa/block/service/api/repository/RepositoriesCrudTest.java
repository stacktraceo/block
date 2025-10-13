package ru.vtb.rtls.ppsa.block.service.api.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.transaction.annotation.Transactional;
import ru.vtb.omni.audit.core.properties.AuditMsProperties;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;
import ru.vtb.rtls.ppsa.block.service.api.configuration.BaseApplicationTest;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqOperationsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockFlagsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqRegistersRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqRegistersValueRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.projection.BalanceProjection;
import ru.vtb.rtls.ppsa.block.service.api.service.BlockingProcessingService;
import ru.vtb.rtls.ppsa.block.service.api.service.BlockingService;
import ru.vtb.rtls.ppsa.block.service.api.service.CreateProductDbService;
import ru.vtb.rtls.ppsa.block.service.api.service.dkkfm.DkkfmBlockingService;
import ru.vtb.rtls.ppsa.block.service.api.service.dkkfm.DkkfmBlockingServiceFacade;
import ru.vtb.rtls.ppsa.block.service.api.service.validator.BlockingRequestValidator;
import ru.vtb.rtls.ppsa.dbmodel.enums.BalanceTypeValues;
import ru.vtb.rtls.ppsa.dbmodel.enums.OperationStatus;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.OperationsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceBlocksEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceFlagsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegisterValuesEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegistersEntity;
import ru.vtb.rtls.ppsa.observability.audit.aspect.SingleMessageAuditAspect;
import ru.vtb.rtls.ppsa.observability.audit.service.SingleMessageAuditService;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static ru.vtb.rtls.ppsa.block.service.api.repository.RepositoriesCrudTestDataHelper.CLOCK;
import static ru.vtb.rtls.ppsa.block.service.api.repository.RepositoriesCrudTestDataHelper.OPERATIONS_ENTITY;
import static ru.vtb.rtls.ppsa.block.service.api.repository.RepositoriesCrudTestDataHelper.PRODUCT_INSTANCE_BLOCK_ENTITY;
import static ru.vtb.rtls.ppsa.block.service.api.repository.RepositoriesCrudTestDataHelper.PRODUCT_INSTANCE_ENTITY;
import static ru.vtb.rtls.ppsa.block.service.api.repository.RepositoriesCrudTestDataHelper.PRODUCT_INSTANCE_FLAGS_ENTITY;
import static ru.vtb.rtls.ppsa.block.service.api.repository.RepositoriesCrudTestDataHelper.REGISTERS_ENTITY;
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
  private JooqRegistersValueRepository registersValueRepository;

  @Autowired
  private JooqProductInstanceBlockRepository productInstanceBlockRepository;

  @Autowired
  private JooqProductInstanceBlockFlagsRepository jooqProductInstanceBlockFlagsRepository;

  @Autowired
  private TimeService timeService;

  @MockBean
  private BlockingProcessingService blockingProcessingService;

  @MockBean
  private BlockingRequestValidator blockingRequestValidator;

  @MockBean
  private BlockingService blockingService;

  @MockBean
  private CreateProductDbService createProductDbService;

  @MockBean
  private DkkfmBlockingService ddkfmBlockingService;

  @MockBean
  private DkkfmBlockingServiceFacade dkkfmBlockingServiceFacade;

  @MockBean
  private AuditMsProperties auditMsProperties;

  @MockBean
  private SingleMessageAuditAspect singleMessageAuditAspect;

  @MockBean
  private SingleMessageAuditService singleMessageAuditService;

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
            (productInstanceId, "BLOCK_TYPE", "STATUS");

    assertNotNull(saved);
    assertEquals(saved.size(), found.size());
  }

  @Test
  public void testBlockUpdateById() {
    ProductInstanceBlocksEntity productInstanceBlocksEntity = PRODUCT_INSTANCE_BLOCK_ENTITY.get();

    ProductInstanceBlocksEntity saved = productInstanceBlockRepository.save(productInstanceBlocksEntity);
    Instant currentInstant = Instant.now(CLOCK);
    productInstanceBlockRepository.updateById(saved.getId(), "UPDATED_STATUS", currentInstant);
    ProductInstanceBlocksEntity updated = productInstanceBlockRepository.findById(saved.getId()).orElse(null);

    assertNotNull(updated);
    assertEquals("UPDATED_STATUS", updated.getStatus());
    assertEquals(currentInstant.plus(Duration.ofHours(3)), updated.getEndDate());
  }

  @Test
  public void testBlockExistsByProductInstanceIdAndBlockTypeAndStatus() {
    ProductInstanceBlocksEntity productInstanceBlocksEntity = PRODUCT_INSTANCE_BLOCK_ENTITY.get();
    productInstanceBlockRepository.save(productInstanceBlocksEntity);

    boolean exists = productInstanceBlockRepository.existsByProductInstanceIdAndBlockTypeAndStatus(productInstanceBlocksEntity.getProductInstanceId(), "BLOCK_TYPE", "STATUS");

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
    ProductInstanceFlagsEntity productInstanceFlagsEntity = PRODUCT_INSTANCE_FLAGS_ENTITY.get();

    ProductInstanceFlagsEntity saved = jooqProductInstanceBlockFlagsRepository.save(productInstanceFlagsEntity);

    assertNotNull(saved);
    assertEquals(saved.getId(), productInstanceFlagsEntity.getId());

    ProductInstanceFlagsEntity found = jooqProductInstanceBlockFlagsRepository.getByProductInstanceId(productInstanceFlagsEntity.getProductInstanceId());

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

    Instant found = operationsRepository.findLatestOperationWithStatus(productInstance.getId(), OperationStatus.EXECUTED.name());

    assertEquals(timeService.toInstant(two.getOperationDate()), found);
  }
}
