package ru.vtb.rtls.ppsa.block.service.api.service.blocking;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import ru.vtb.ppsa.block.model.dto.blocking.request.db.CreateDbRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.db.CreateDbResponseDto;
import ru.vtb.rtls.ppsa.api.generator.exception.PpsaBusinessException;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;
import ru.vtb.rtls.ppsa.block.service.api.configuration.TimeTestConfiguration;
import ru.vtb.rtls.ppsa.block.service.api.facade.BlockingServiceFacade;
import ru.vtb.rtls.ppsa.block.service.api.mapper.BlockingEventMapper;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockFlagsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqRegisterValueRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqRegistersRepository;
import ru.vtb.rtls.ppsa.block.service.api.service.BlockingProcessingService;
import ru.vtb.rtls.ppsa.block.service.api.service.BlockingService;
import ru.vtb.rtls.ppsa.block.service.api.service.CreateProductDbService;
import ru.vtb.rtls.ppsa.block.service.api.service.StreamingService;
import ru.vtb.rtls.ppsa.block.service.api.service.validator.BlockingRequestValidator;
import ru.vtb.rtls.ppsa.calcbalance.service.CalcBalanceBalanceAvailableService;
import ru.vtb.rtls.ppsa.calcbalance.service.CalcBalanceHeldAmountService;
import ru.vtb.rtls.ppsa.calcbalance.service.CalcBalancePostBlockService;
import ru.vtb.rtls.ppsa.dbmodel.EtagService;
import ru.vtb.rtls.ppsa.dbmodel.enums.BlockType;
import ru.vtb.rtls.ppsa.dbmodel.enums.InstanceStatus;
import ru.vtb.rtls.ppsa.dbmodel.repository.ProductInstanceBlocksRepository;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegistersEntity;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static ru.vtb.ppsa.block.model.dto.base.BlockingStatus.ACTIVATED;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E901;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E903;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E917;
import static ru.vtb.rtls.ppsa.block.service.api.service.blocking.CreateProductDbServiceTestUtils.SOME_CLIENT_BLOCK_ID;
import static ru.vtb.rtls.ppsa.block.service.api.service.blocking.CreateProductDbServiceTestUtils.SOME_FULL_BLOCK_ID;
import static ru.vtb.rtls.ppsa.block.service.api.service.blocking.CreateProductDbServiceTestUtils.SOME_MAIN_REGISTER_ACC_GLOBAL_ID;
import static ru.vtb.rtls.ppsa.block.service.api.service.blocking.CreateProductDbServiceTestUtils.SOME_MAIN_REGISTER_ID;
import static ru.vtb.rtls.ppsa.block.service.api.service.blocking.CreateProductDbServiceTestUtils.SOME_PRODUCT_INSTANCE_ID;
import static ru.vtb.rtls.ppsa.block.service.api.service.blocking.CreateProductDbServiceTestUtils.SOME_REQUEST_BLOCK_GUID;
import static ru.vtb.rtls.ppsa.block.service.api.service.blocking.CreateProductDbServiceTestUtils.assertResponse;
import static ru.vtb.rtls.ppsa.block.service.api.service.blocking.CreateProductDbServiceTestUtils.getProductInstanceBlockEntity;
import static ru.vtb.rtls.ppsa.block.service.api.service.blocking.CreateProductDbServiceTestUtils.getProductInstanceEntity;
import static ru.vtb.rtls.ppsa.block.service.api.service.blocking.CreateProductDbServiceTestUtils.getRequest;
import static ru.vtb.rtls.ppsa.block.service.api.service.blocking.CreateProductDbServiceTestUtils.setUpMocks;
import static ru.vtb.rtls.ppsa.block.service.api.service.blocking.CreateProductDbServiceTestUtils.verifyBlockIsClosed;
import static ru.vtb.rtls.ppsa.block.service.api.service.blocking.CreateProductDbServiceTestUtils.verifyMainRegisterIsReceived;
import static ru.vtb.rtls.ppsa.block.service.api.service.blocking.CreateProductDbServiceTestUtils.verifyNewBlockIsCreated;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = CreateProductDbServiceTest.Config.class)
class CreateProductDbServiceTest {

  private static final RegistersEntity accGlobalIdProjection = new RegistersEntity();

  @MockitoBean
  private BlockingEventMapper blockingEventMapper;
  @MockitoBean
  private EtagService etagService;
  @MockitoBean
  private BlockingRequestValidator blockingRequestValidator;
  @MockitoBean
  private ProductInstanceBlocksRepository productInstanceBlockRepository;
  @MockitoBean
  private JooqProductInstanceRepository jooqProductInstanceRepository;
  @MockitoBean
  private JooqProductInstanceBlockRepository jooqProductInstanceBlockRepository;
  @MockitoBean
  private JooqProductInstanceBlockFlagsRepository jooqProductInstanceFlagsRepository;
  @MockitoBean
  private JooqRegistersRepository jooqRegistersRepository;
  @MockitoBean
  private JooqRegisterValueRepository jooqRegistersValueRepository;
  @MockitoBean
  private CalcBalanceBalanceAvailableService calcBalanceBalanceAvailableService;
  @MockitoBean
  private CalcBalancePostBlockService calcBalancePostBlockService;
  @Autowired
  private BlockingServiceFacade blockingServiceFacade;
  @Autowired
  private CreateProductDbService createProductDbService;
  @MockitoBean
  private StreamingService streamingService;
  @MockitoBean
  private CalcBalanceHeldAmountService calcBalanceHeldAmountService;

  @BeforeEach
  public void setUpSuccessfulScenario() {
    setUpMocks(jooqProductInstanceBlockRepository, jooqProductInstanceRepository, jooqRegistersRepository, BlockType.DB_FULL, BlockType.DB_CLIENT);
    accGlobalIdProjection.setId(SOME_MAIN_REGISTER_ID);
    accGlobalIdProjection.setAccGlobalId(SOME_MAIN_REGISTER_ACC_GLOBAL_ID);
  }


  @ParameterizedTest(name = "Получение E901 когда тип переданной блокировки ({0}) отличается от DB_FULL или DB_CLIENT")
  @ValueSource(strings = {"COURT_ID", "HARDDT"})
  @DisplayName("Получение E901 когда тип переданной блокировки отличается от 'DB_FULL' или 'DB_CLIENT'")
  void whenIncorrectBlockTypeIsPassed_thenReturnE901(String blockTypeCode) {
    ProductInstanceEntity productInstanceEntity = getProductInstanceEntity(InstanceStatus.ACTIVATED);
    when(jooqProductInstanceRepository.findByIdWithLock(any())).thenReturn(Optional.of(productInstanceEntity));
    CreateDbRequestDto request = getRequest(BlockType.valueOf(blockTypeCode));
    PpsaBusinessException exception = assertThrows(PpsaBusinessException.class,
        () -> blockingServiceFacade.createDb(request));

    assertThat(exception.getErrorCode(), equalTo(E901.getCode()));
    verifyNoInteractions(productInstanceBlockRepository, jooqRegistersRepository, streamingService);
  }

  @ParameterizedTest(name = "Получение E917 когда существующая блокировка уже найдена. Передан blockType - {0}")
  @EnumSource(value = BlockType.class, names = {"DB_FULL", "DB_CLIENT"})
  @DisplayName("Получение E917 когда существующая блокировка уже найдена")
  void whenExistingBlockIsAlreadyFound_thenReturnE917(BlockType blockTypeCode) {
    ProductInstanceEntity productInstanceEntity = getProductInstanceEntity(InstanceStatus.ACTIVATED);
    when(jooqProductInstanceRepository.findByIdWithLock(any())).thenReturn(Optional.of(productInstanceEntity));
    when(jooqProductInstanceBlockRepository.existsByProductInstanceIdAndBlockTypeAndStatus(eq(SOME_PRODUCT_INSTANCE_ID), eq(blockTypeCode),
        eq(ACTIVATED.getName())))
        .thenReturn(true);

    PpsaBusinessException exception = assertThrows(PpsaBusinessException.class,
        () -> blockingServiceFacade.createDb(getRequest(blockTypeCode)));

    assertThat(exception.getErrorCode(), equalTo(E917.getCode()));
    verifyNoInteractions(jooqRegistersRepository, streamingService);
  }

  @ParameterizedTest(name = "Получение E903 когда существующая блокировка уже найдена. Передан blockType - {0}")
  @EnumSource(value = BlockType.class, names = {"DB_FULL", "DB_CLIENT"})
  @DisplayName("Получение E903 когда существующая блокировка уже найдена")
  void whenBlockWithTheSameGuidIsAlreadyFound_thenReturnE903(BlockType blockTypeCode) {
    ProductInstanceEntity productInstanceEntity = getProductInstanceEntity(InstanceStatus.ACTIVATED);
    when(jooqProductInstanceRepository.findByIdWithLock(any())).thenReturn(Optional.of(productInstanceEntity));
    when(jooqProductInstanceBlockRepository.existsByBlockGuid(eq(SOME_REQUEST_BLOCK_GUID)))
        .thenReturn(true);

    PpsaBusinessException exception = assertThrows(PpsaBusinessException.class,
        () -> blockingServiceFacade.createDb(getRequest(blockTypeCode)));

    assertThat(exception.getErrorCode(), equalTo(E903.getCode()));
    verifyNoInteractions(jooqRegistersRepository, streamingService);
  }

  @Test
  @DisplayName("Неуспешное создание ареста, не найден экземпляр продукта")
  public void whenCreateBankruptWithNoProductInstance_thenThrowE1600() {
    CreateDbRequestDto request = getRequest(BlockType.DB_FULL);
    ProductInstanceEntity productInstanceEntity = getProductInstanceEntity(InstanceStatus.CLOSED);

    when(jooqProductInstanceRepository.findByIdWithLock(any())).thenReturn(Optional.of(productInstanceEntity));
    when(jooqRegistersRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(any(), eq(false))).thenReturn(accGlobalIdProjection);
    PpsaBusinessException businessServiceException = assertThrows(PpsaBusinessException.class,
        () -> blockingServiceFacade.createDb(request));
    verifyNoInteractions(streamingService);
    assertEquals(1629, businessServiceException.getErrorCode());
    assertEquals("Неверный статус ЭП.", businessServiceException.getMessage());
  }

  @Test
  @DisplayName("Неуспешное создание ареста, не найден экземпляр продукта")
  public void whenCreateBankruptWithNoProductInstance_thenThrowE1629() {
    CreateDbRequestDto request = getRequest(BlockType.DB_FULL);
    when(jooqRegistersRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(any(), eq(false))).thenReturn(accGlobalIdProjection);
    PpsaBusinessException businessServiceException = assertThrows(PpsaBusinessException.class,
        () -> blockingServiceFacade.createDb(request));
    verifyNoInteractions(streamingService);
    assertEquals(1600, businessServiceException.getErrorCode());
    assertEquals("Экземпляр продукта не найден.", businessServiceException.getMessage());
  }

  @Test
  @DisplayName("Закрытие активной блокировки типа DB_CLIENT если она найдена и создание новой типа DB_FULL")
  void whenBlockWithExistingDbClientTypeIsFound_thenShouldCloseIt() {
    ProductInstanceEntity productInstanceEntity = getProductInstanceEntity(InstanceStatus.ACTIVATED);
    when(jooqProductInstanceRepository.findByIdWithLock(any())).thenReturn(Optional.of(productInstanceEntity));
    when(jooqProductInstanceBlockRepository.findAllByProductInstanceIdAndBlockTypeAndStatus(eq(SOME_PRODUCT_INSTANCE_ID), eq(BlockType.DB_CLIENT),
        eq(ACTIVATED.getName())))
        .thenReturn(List.of(getProductInstanceBlockEntity(SOME_CLIENT_BLOCK_ID)));
    when(jooqRegistersRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(any(), eq(true))).thenReturn(accGlobalIdProjection);

    CreateDbResponseDto responseDataDto = blockingServiceFacade.createDb(getRequest(BlockType.DB_FULL));

    verifyBlockIsClosed(jooqProductInstanceBlockRepository, SOME_CLIENT_BLOCK_ID);
    verifyNewBlockIsCreated(jooqProductInstanceBlockRepository, BlockType.DB_FULL);
    verifyMainRegisterIsReceived(jooqRegistersRepository);
    verify(streamingService, times(1)).streamDb(any());
    assertResponse(responseDataDto);
  }

  @Test
  @DisplayName("Закрытие активной блокировки типа DB_FULL если она найдена и создание новой типа DB_CLIENT")
  void whenBlockWithExistingDbFullTypeIsFound_thenShouldCloseIt() {
    ProductInstanceEntity productInstanceEntity = getProductInstanceEntity(InstanceStatus.ACTIVATED);
    when(jooqProductInstanceRepository.findByIdWithLock(any())).thenReturn(Optional.of(productInstanceEntity));
    when(jooqProductInstanceBlockRepository.findAllByProductInstanceIdAndBlockTypeAndStatus(eq(SOME_PRODUCT_INSTANCE_ID), eq(BlockType.DB_FULL),
        eq(ACTIVATED.getName())))
        .thenReturn(List.of(getProductInstanceBlockEntity(SOME_FULL_BLOCK_ID)));
    when(jooqRegistersRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(any(), eq(true))).thenReturn(accGlobalIdProjection);

    CreateDbResponseDto responseDataDto = blockingServiceFacade.createDb(getRequest(BlockType.DB_CLIENT));

    verifyBlockIsClosed(jooqProductInstanceBlockRepository, SOME_FULL_BLOCK_ID);
    verifyNewBlockIsCreated(jooqProductInstanceBlockRepository, BlockType.DB_CLIENT);
    verifyMainRegisterIsReceived(jooqRegistersRepository);
    verify(streamingService, times(1)).streamDb(any());
    assertResponse(responseDataDto);
  }

  @Configuration
  @Import(TimeTestConfiguration.class)
  static class Config {

    @Bean
    CreateProductDbService createProductDbService(
        JooqProductInstanceBlockRepository productInstanceBlockRepository,
        JooqRegistersRepository registersRepository,
        JooqProductInstanceBlockFlagsRepository jooqProductInstanceBlockRepository,
        TimeService timeService) {
      return new CreateProductDbService(
          productInstanceBlockRepository,
          registersRepository,
          jooqProductInstanceBlockRepository,
          timeService);
    }

    @Bean
    BlockingProcessingService createBlockingServiceFacade(
        JooqProductInstanceRepository jooqProductInstanceRepository,
        BlockingService blockingService,
        CreateProductDbService createProductDbService,
        EtagService etagService
    ) {
      return new BlockingProcessingService(jooqProductInstanceRepository, blockingService, createProductDbService, etagService
      );
    }

    @Bean
    BlockingService blockingService(BlockingRequestValidator blockingRequestValidator,
                                    JooqProductInstanceBlockRepository jooqProductInstanceBlockRepository,
                                    JooqRegistersRepository jooqRegistersRepository,
                                    JooqProductInstanceBlockFlagsRepository jooqProductInstanceFlagsRepository,
                                    JooqRegisterValueRepository jooqRegistersValueRepository,
                                    JooqProductInstanceRepository jooqProductInstanceRepository,
                                    BlockingEventMapper mapper,
                                    TimeService timeService,
                                    CalcBalanceBalanceAvailableService calcBalanceBalanceAvailableService,
                                    CalcBalancePostBlockService calcBalancePostBlockService,
                                    CalcBalanceHeldAmountService calcBalanceHeldAmountService) {
      return new BlockingService(blockingRequestValidator,
          jooqProductInstanceBlockRepository,
          jooqRegistersRepository,
          jooqProductInstanceRepository,
          jooqProductInstanceFlagsRepository,
          jooqRegistersValueRepository,
          mapper,
          timeService,
          calcBalanceBalanceAvailableService,
          calcBalancePostBlockService,
          calcBalanceHeldAmountService
      );
    }

    @Bean
    BlockingServiceFacade blockingCommonFacade(BlockingProcessingService blockingProcessingService,
                                               StreamingService streamingService) {
      return new BlockingServiceFacade(blockingProcessingService, streamingService);
    }

    @Bean
    TimeService timeService(Clock clock) {
      return new TimeService(clock);
    }
  }
}