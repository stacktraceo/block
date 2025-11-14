package ru.vtb.rtls.ppsa.block.service.api.service.blocking;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import ru.vtb.ppsa.block.model.dto.blocking.request.db.CreateDbRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.db.CreateDbResponseDto;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;
import ru.vtb.rtls.ppsa.block.service.api.configuration.TimeTestConfiguration;
import ru.vtb.rtls.ppsa.block.service.api.mapper.BlockingEventMapper;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockFlagsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqRegistersRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqRegistersValueRepository;
import ru.vtb.rtls.ppsa.block.service.api.service.BlockingProcessingService;
import ru.vtb.rtls.ppsa.block.service.api.service.BlockingService;
import ru.vtb.rtls.ppsa.block.service.api.service.BlockingServiceFacade;
import ru.vtb.rtls.ppsa.block.service.api.service.CreateProductDbService;
import ru.vtb.rtls.ppsa.block.service.api.service.StreamingService;
import ru.vtb.rtls.ppsa.block.service.api.service.validator.BlockingRequestValidator;
import ru.vtb.rtls.ppsa.calcbalance.service.CalcBalanceBalanceAvailableService;
import ru.vtb.rtls.ppsa.calcbalance.service.CalcBalanceHeldAmountService;
import ru.vtb.rtls.ppsa.calcbalance.service.CalcBalancePostBlockService;
import ru.vtb.rtls.ppsa.dbmodel.enums.InstanceStatus;
import ru.vtb.rtls.ppsa.dbmodel.repository.ProductInstanceBlocksRepository;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegistersEntity;
import ru.vtb.rtls.ppsa.observability.exception.BusinessServiceException;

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
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E901;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E903;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E917;
import static ru.vtb.rtls.ppsa.block.service.api.service.blocking.CreateProductDbServiceTestUtils.DB_CLIENT_CODE;
import static ru.vtb.rtls.ppsa.block.service.api.service.blocking.CreateProductDbServiceTestUtils.DB_FULL_CODE;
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

  @MockBean
  private BlockingEventMapper blockingEventMapper;
  @MockBean
  private BlockingRequestValidator blockingRequestValidator;
  @MockBean
  private ProductInstanceBlocksRepository productInstanceBlockRepository;
  @MockBean
  private JooqProductInstanceRepository jooqProductInstanceRepository;
  @MockBean
  private JooqProductInstanceBlockRepository jooqProductInstanceBlockRepository;
  @MockBean
  private JooqProductInstanceBlockFlagsRepository jooqProductInstanceFlagsRepository;
  @MockBean
  private JooqRegistersRepository jooqRegistersRepository;
  @MockBean
  private JooqRegistersValueRepository jooqRegistersValueRepository;
  @MockBean
  private CalcBalanceBalanceAvailableService calcBalanceBalanceAvailableService;
  @MockBean
  private CalcBalancePostBlockService calcBalancePostBlockService;
  @Autowired
  private BlockingServiceFacade blockingServiceFacade;
  @Autowired
  private CreateProductDbService createProductDbService;
  @MockBean
  private StreamingService streamingService;
  @MockBean
  private CalcBalanceHeldAmountService calcBalanceHeldAmountService;

  @BeforeEach
  public void setUpSuccessfulScenario() {
    setUpMocks(jooqProductInstanceBlockRepository, jooqProductInstanceRepository, jooqRegistersRepository, DB_FULL_CODE, DB_CLIENT_CODE);
    accGlobalIdProjection.setId(SOME_MAIN_REGISTER_ID);
    accGlobalIdProjection.setAccGlobalId(SOME_MAIN_REGISTER_ACC_GLOBAL_ID);
  }


  @ParameterizedTest(name = "Получение E901 когда тип переданной блокировки ({0}) отличается от DB_FULL или DB_CLIENT")
  @ValueSource(strings = {"another_block", "DBFULL"})
  @DisplayName("Получение E901 когда тип переданной блокировки отличается от 'DB_FULL' или 'DB_CLIENT'")
  void whenIncorrectBlockTypeIsPassed_thenReturnE901(String blockTypeCode) {
    ProductInstanceEntity productInstanceEntity = getProductInstanceEntity(InstanceStatus.ACTIVATED);
    when(jooqProductInstanceRepository.findByIdWithLock(any())).thenReturn(Optional.of(productInstanceEntity));
    CreateDbRequestDto request = getRequest(blockTypeCode);
    BusinessServiceException exception = assertThrows(BusinessServiceException.class,
        () -> blockingServiceFacade.createDb(request));

    assertThat(exception.getBusinessCode(), equalTo(E901.code()));
    verifyNoInteractions(productInstanceBlockRepository, jooqRegistersRepository, streamingService);
  }

  @ParameterizedTest(name = "Получение E917 когда существующая блокировка уже найдена. Передан blockType - {0}")
  @ValueSource(strings = {DB_FULL_CODE, DB_CLIENT_CODE})
  @DisplayName("Получение E917 когда существующая блокировка уже найдена")
  void whenExistingBlockIsAlreadyFound_thenReturnE917(String blockTypeCode) {
    ProductInstanceEntity productInstanceEntity = getProductInstanceEntity(InstanceStatus.ACTIVATED);
    when(jooqProductInstanceRepository.findByIdWithLock(any())).thenReturn(Optional.of(productInstanceEntity));
    when(jooqProductInstanceBlockRepository.existsByProductInstanceIdAndBlockTypeAndStatus(eq(SOME_PRODUCT_INSTANCE_ID), eq(blockTypeCode),
        eq(ACTIVATED.getName())))
        .thenReturn(true);

    BusinessServiceException exception = assertThrows(BusinessServiceException.class,
        () -> blockingServiceFacade.createDb(getRequest(blockTypeCode)));

    assertThat(exception.getBusinessCode(), equalTo(E917.code()));
    verifyNoInteractions(jooqRegistersRepository, streamingService);
  }

  @ParameterizedTest(name = "Получение E903 когда существующая блокировка уже найдена. Передан blockType - {0}")
  @ValueSource(strings = {DB_FULL_CODE, DB_CLIENT_CODE})
  @DisplayName("Получение E903 когда существующая блокировка уже найдена")
  void whenBlockWithTheSameGuidIsAlreadyFound_thenReturnE903(String blockTypeCode) {
    ProductInstanceEntity productInstanceEntity = getProductInstanceEntity(InstanceStatus.ACTIVATED);
    when(jooqProductInstanceRepository.findByIdWithLock(any())).thenReturn(Optional.of(productInstanceEntity));
    when(jooqProductInstanceBlockRepository.existsByBlockGuid(eq(SOME_REQUEST_BLOCK_GUID)))
        .thenReturn(true);

    BusinessServiceException exception = assertThrows(BusinessServiceException.class,
        () -> blockingServiceFacade.createDb(getRequest(blockTypeCode)));

    assertThat(exception.getBusinessCode(), equalTo(E903.code()));
    verifyNoInteractions(jooqRegistersRepository, streamingService);
  }

  @Test
  @DisplayName("Неуспешное создание ареста, не найден экземпляр продукта")
  public void whenCreateBankruptWithNoProductInstance_thenThrowE1600() {
    CreateDbRequestDto request = getRequest(DB_FULL_CODE);
    ProductInstanceEntity productInstanceEntity = getProductInstanceEntity(InstanceStatus.CLOSED);

    when(jooqProductInstanceRepository.findByIdWithLock(any())).thenReturn(Optional.of(productInstanceEntity));
    when(jooqRegistersRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(any(), eq(false))).thenReturn(accGlobalIdProjection);
    BusinessServiceException businessServiceException = assertThrows(BusinessServiceException.class,
        () -> blockingServiceFacade.createDb(request));
    verifyNoInteractions(streamingService);
    assertEquals(1629, businessServiceException.getBusinessCode());
    assertEquals("Экземпляр продукта неактивен (находится в статусе close)", businessServiceException.getMessage());
  }

  @Test
  @DisplayName("Неуспешное создание ареста, не найден экземпляр продукта")
  public void whenCreateBankruptWithNoProductInstance_thenThrowE1629() {
    CreateDbRequestDto request = getRequest(DB_FULL_CODE);
    when(jooqRegistersRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(any(), eq(false))).thenReturn(accGlobalIdProjection);
    BusinessServiceException businessServiceException = assertThrows(BusinessServiceException.class,
        () -> blockingServiceFacade.createDb(request));
    verifyNoInteractions(streamingService);
    assertEquals(1600, businessServiceException.getBusinessCode());
    assertEquals("Экземпляр продукта не найден.", businessServiceException.getMessage());
  }

  @Test
  @DisplayName("Закрытие активной блокировки типа DB_CLIENT если она найдена и создание новой типа DB_FULL")
  void whenBlockWithExistingDbClientTypeIsFound_thenShouldCloseIt() {
    ProductInstanceEntity productInstanceEntity = getProductInstanceEntity(InstanceStatus.ACTIVATED);
    when(jooqProductInstanceRepository.findByIdWithLock(any())).thenReturn(Optional.of(productInstanceEntity));
    when(jooqProductInstanceBlockRepository.findAllByProductInstanceIdAndBlockTypeAndStatus(eq(SOME_PRODUCT_INSTANCE_ID), eq(DB_CLIENT_CODE),
        eq(ACTIVATED.getName())))
        .thenReturn(List.of(getProductInstanceBlockEntity(SOME_CLIENT_BLOCK_ID)));
    when(jooqRegistersRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(any(), eq(true))).thenReturn(accGlobalIdProjection);

    CreateDbResponseDto responseDataDto = blockingServiceFacade.createDb(getRequest(DB_FULL_CODE));

    verifyBlockIsClosed(jooqProductInstanceBlockRepository, SOME_CLIENT_BLOCK_ID);
    verifyNewBlockIsCreated(jooqProductInstanceBlockRepository, DB_FULL_CODE);
    verifyMainRegisterIsReceived(jooqRegistersRepository);
    verify(streamingService, times(1)).streamDb(any());
    assertResponse(responseDataDto);
  }

  @Test
  @DisplayName("Закрытие активной блокировки типа DB_FULL если она найдена и создание новой типа DB_CLIENT")
  void whenBlockWithExistingDbFullTypeIsFound_thenShouldCloseIt() {
    ProductInstanceEntity productInstanceEntity = getProductInstanceEntity(InstanceStatus.ACTIVATED);
    when(jooqProductInstanceRepository.findByIdWithLock(any())).thenReturn(Optional.of(productInstanceEntity));
    when(jooqProductInstanceBlockRepository.findAllByProductInstanceIdAndBlockTypeAndStatus(eq(SOME_PRODUCT_INSTANCE_ID), eq(DB_FULL_CODE),
        eq(ACTIVATED.getName())))
        .thenReturn(List.of(getProductInstanceBlockEntity(SOME_FULL_BLOCK_ID)));
    when(jooqRegistersRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(any(), eq(true))).thenReturn(accGlobalIdProjection);

    CreateDbResponseDto responseDataDto = blockingServiceFacade.createDb(getRequest(DB_CLIENT_CODE));

    verifyBlockIsClosed(jooqProductInstanceBlockRepository, SOME_FULL_BLOCK_ID);
    verifyNewBlockIsCreated(jooqProductInstanceBlockRepository, DB_CLIENT_CODE);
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
        JooqProductInstanceRepository jooqProductInstanceRepository, BlockingService blockingService,
        CreateProductDbService createProductDbService) {
      return new BlockingProcessingService(jooqProductInstanceRepository, blockingService, createProductDbService);
    }

    @Bean
    BlockingService blockingService(BlockingRequestValidator blockingRequestValidator,
                                    JooqProductInstanceBlockRepository jooqProductInstanceBlockRepository,
                                    JooqRegistersRepository jooqRegistersRepository,
                                    JooqProductInstanceBlockFlagsRepository jooqProductInstanceFlagsRepository,
                                    JooqRegistersValueRepository jooqRegistersValueRepository,
                                    BlockingEventMapper mapper,
                                    TimeService timeService,
                                    CalcBalanceBalanceAvailableService calcBalanceBalanceAvailableService,
                                    CalcBalancePostBlockService calcBalancePostBlockService,
                                    CalcBalanceHeldAmountService calcBalanceHeldAmountService) {
      return new BlockingService(blockingRequestValidator,
          jooqProductInstanceBlockRepository,
          jooqRegistersRepository,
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