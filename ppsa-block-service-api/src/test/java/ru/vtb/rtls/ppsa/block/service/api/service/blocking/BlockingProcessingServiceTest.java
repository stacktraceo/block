package ru.vtb.rtls.ppsa.block.service.api.service.blocking;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import ru.vtb.ppsa.block.model.dto.blocking.request.arrest.ArrestProductInstanceBlockDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.arrest.ArrestRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.cancel.CancelRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.change.ChangeReqDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.suspension.SuspensionCourtBankruptProdInstBlockDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.suspension.SuspensionDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.techarrest.TechArrestProductInstanceBlockDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.techarrest.TechArrestRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.BlockingResponseDto;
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
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceBlocksEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceFlagsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegistersEntity;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constants.CurrencyCodes.RUB;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = BlockingProcessingServiceTest.Config.class)
public class BlockingProcessingServiceTest {
  private static final UUID SOME_PRODUCT_INSTANCE_ID = UUID.fromString("18316645-8913-43bc-b930-fad22480dde4");
  private static final ProductInstanceEntity PRODUCT_INSTANCE = new ProductInstanceEntity();
  private static final ProductInstanceBlocksEntity PRODUCT_INSTANCE_BLOCK = new ProductInstanceBlocksEntity();
  private static final ProductInstanceFlagsEntity PRODUCT_INSTANCE_FLAGS = new ProductInstanceFlagsEntity();
  private static final ObjectMapper mapper = new ObjectMapper();
  private static final RegistersEntity accGlobalIdProjection = new RegistersEntity();

  @Autowired
  private BlockingServiceFacade blockingServiceFacade;
  @Autowired
  private TimeService timeService;

  @MockitoBean
  private CreateProductDbService createProductDbService;
  @MockitoBean
  private EtagService etagService;
  @MockitoBean
  private BlockingEventMapper blockingEventMapper;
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
  @MockitoBean
  private StreamingService streamingService;
  @MockitoBean
  private CalcBalanceHeldAmountService calcBalanceHeldAmountService;

  @BeforeEach
  void before() {
    PRODUCT_INSTANCE.setId(SOME_PRODUCT_INSTANCE_ID);
    PRODUCT_INSTANCE.setProductInstanceNumber("NS");
    PRODUCT_INSTANCE.setMdmIdOwner("111222333");
    PRODUCT_INSTANCE.setStatus(InstanceStatus.ACTIVATED);
    PRODUCT_INSTANCE_BLOCK.setStartDate(timeService.getCurrentInstant());
    PRODUCT_INSTANCE_FLAGS.setHasBlock(0);
    PRODUCT_INSTANCE_FLAGS.setHasLock(0);
    accGlobalIdProjection.setId(UUID.randomUUID());
    accGlobalIdProjection.setAccGlobalId(UUID.randomUUID());
  }

  @Test
  @DisplayName("Успешное создание ареста")
  public void createArrestSuccess() throws IOException {
    ArrestRequestDto arrestRequestDataDto =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/ArrestRequestDto.json"), ArrestRequestDto.class);
    when(jooqRegistersRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(any(), eq(true))).thenReturn(accGlobalIdProjection);
    when(jooqProductInstanceRepository.findByIdWithLock(any())).thenReturn(Optional.of(PRODUCT_INSTANCE));
    when(jooqProductInstanceFlagsRepository.findByProduct(any())).thenReturn(PRODUCT_INSTANCE_FLAGS);
    BlockingResponseDto createArrestResp = blockingServiceFacade.createArrest(arrestRequestDataDto);
    ArgumentCaptor<ProductInstanceBlocksEntity> captor = ArgumentCaptor.captor();
    verify(jooqProductInstanceBlockRepository).save(captor.capture());
    verify(streamingService, times(1)).streamBlocking(any());
    ProductInstanceBlocksEntity savedProductInstanceBlock = captor.getValue();

    assertEquals(savedProductInstanceBlock.getDictCurrencyValue(), RUB);
    assertNotEquals(PRODUCT_INSTANCE.getStatus(), InstanceStatus.CLOSED);
    validateArrestSavedBlock(savedProductInstanceBlock, arrestRequestDataDto.getData().getProductInstanceBlock());
    assertNotNull(createArrestResp);
  }

  @Test
  @DisplayName("Неуспешное создание ареста, не найден экземпляр продукта")
  public void whenCreateArrestWithNoProductInstance_thenThrowE1600() throws IOException {
    ArrestRequestDto arrestRequestDataDto =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/ArrestRequestDto.json"), ArrestRequestDto.class);
    when(jooqRegistersRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(any(), eq(true))).thenReturn(accGlobalIdProjection);
    PpsaBusinessException businessServiceException = assertThrows(PpsaBusinessException.class,
        () -> blockingServiceFacade.createArrest(arrestRequestDataDto));
    verify(streamingService, times(0)).streamBlocking(any());
    assertEquals(1600, businessServiceException.getErrorCode());
    assertEquals("Экземпляр продукта не найден.", businessServiceException.getMessage());
  }

  @Test
  @DisplayName("Успешное создание тех ареста")
  public void createTechArrestSuccess() throws IOException {
    TechArrestRequestDto techArrestRequestDto =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/TechArrestRequestDto.json"), TechArrestRequestDto.class);
    when(jooqRegistersRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(any(), eq(true))).thenReturn(accGlobalIdProjection);
    when(jooqProductInstanceRepository.findByIdWithLock(any())).thenReturn(Optional.of(PRODUCT_INSTANCE));
    when(jooqProductInstanceFlagsRepository.findByProduct(any())).thenReturn(PRODUCT_INSTANCE_FLAGS);
    BlockingResponseDto techArrestResp = blockingServiceFacade.createTechArrest(techArrestRequestDto);
    ArgumentCaptor<ProductInstanceBlocksEntity> captor = ArgumentCaptor.captor();
    verify(jooqProductInstanceBlockRepository).save(captor.capture());
    verify(streamingService, times(1)).streamBlocking(any());
    ProductInstanceBlocksEntity savedProductInstanceBlock = captor.getValue();
    validateTechArrestSavedBlock(savedProductInstanceBlock, techArrestRequestDto.getData().getProductInstanceBlock());
    assertNotNull(techArrestResp);
  }

  @Test
  @DisplayName("Успешное создание приостановления")
  public void createSuspensionSuccess() throws IOException {
    SuspensionDto suspensionCourtBankruptDto =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/SuspensionRequestDto.json"), SuspensionDto.class);
    when(jooqRegistersRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(any(), eq(true))).thenReturn(accGlobalIdProjection);
    when(jooqProductInstanceRepository.findByIdWithLock(any())).thenReturn(Optional.of(PRODUCT_INSTANCE));
    when(jooqProductInstanceFlagsRepository.findByProduct(any())).thenReturn(PRODUCT_INSTANCE_FLAGS);
    BlockingResponseDto suspensionCourtBankruptResp = blockingServiceFacade.suspension(suspensionCourtBankruptDto);
    ArgumentCaptor<ProductInstanceBlocksEntity> captor = ArgumentCaptor.captor();
    verify(jooqProductInstanceBlockRepository).save(captor.capture());
    verify(streamingService, times(1)).streamBlocking(any());
    ProductInstanceBlocksEntity savedProductInstanceBlock = captor.getValue();

    validateSuspensionSavedBlock(savedProductInstanceBlock, suspensionCourtBankruptDto.getData().getProductInstanceBlock());
    assertNotNull(suspensionCourtBankruptResp);
  }

  @Test
  @DisplayName("Неуспешное создание приостановления, не найден экземпляр продукта")
  public void whenCreateSuspensionWithNoProductInstance_thenThrowE1600() throws IOException {
    SuspensionDto suspensionCourtBankruptDto =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/SuspensionRequestDto.json"), SuspensionDto.class);
    when(jooqRegistersRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(any(), eq(true))).thenReturn(accGlobalIdProjection);
    PpsaBusinessException businessServiceException = assertThrows(PpsaBusinessException.class,
        () -> blockingServiceFacade.suspension(suspensionCourtBankruptDto));
    verify(streamingService, times(0)).streamBlocking(any());
    assertEquals(1600, businessServiceException.getErrorCode());
    assertEquals("Экземпляр продукта не найден.", businessServiceException.getMessage());
  }

  @Test
  @DisplayName("Успешное создание блокировки по суду")
  public void createCourtSuccess() throws IOException {
    SuspensionDto suspensionCourtBankruptDto =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/SuspensionRequestDto.json"), SuspensionDto.class);
    when(jooqRegistersRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(any(), eq(true))).thenReturn(accGlobalIdProjection);
    when(jooqProductInstanceRepository.findByIdWithLock(any())).thenReturn(Optional.of(PRODUCT_INSTANCE));
    when(jooqProductInstanceFlagsRepository.findByProduct(any())).thenReturn(PRODUCT_INSTANCE_FLAGS);
    BlockingResponseDto suspensionCourtBankruptResp = blockingServiceFacade.court(suspensionCourtBankruptDto);
    ArgumentCaptor<ProductInstanceBlocksEntity> captor = ArgumentCaptor.captor();
    verify(jooqProductInstanceBlockRepository).save(captor.capture());
    verify(streamingService, times(1)).streamBlocking(any());
    ProductInstanceBlocksEntity savedProductInstanceBlock = captor.getValue();

    validateSuspensionSavedBlock(savedProductInstanceBlock, suspensionCourtBankruptDto.getData().getProductInstanceBlock());
    assertNotNull(suspensionCourtBankruptResp);
  }

  @Test
  @DisplayName("Неуспешное создание блокировки по суду, не найден экземпляр продукта")
  public void whenCreateCourtWithNoProductInstance_thenThrowE1600() throws IOException {
    SuspensionDto suspensionCourtBankruptDto =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/SuspensionRequestDto.json"), SuspensionDto.class);
    when(jooqRegistersRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(any(), eq(true))).thenReturn(accGlobalIdProjection);
    PpsaBusinessException businessServiceException = assertThrows(PpsaBusinessException.class,
        () -> blockingServiceFacade.court(suspensionCourtBankruptDto));
    verify(streamingService, times(0)).streamBlocking(any());
    assertEquals(1600, businessServiceException.getErrorCode());
    assertEquals("Экземпляр продукта не найден.", businessServiceException.getMessage());
  }

  @Test
  @DisplayName("Успешное создание блокировки по банкротству")
  public void createBankruptSuccess() throws IOException {
    SuspensionDto suspensionCourtBankruptDto =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/SuspensionRequestDto.json"), SuspensionDto.class);
    when(jooqRegistersRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(any(), eq(true))).thenReturn(accGlobalIdProjection);
    when(jooqProductInstanceRepository.findByIdWithLock(any())).thenReturn(Optional.of(PRODUCT_INSTANCE));
    when(jooqProductInstanceFlagsRepository.findByProduct(any())).thenReturn(PRODUCT_INSTANCE_FLAGS);
    BlockingResponseDto suspensionCourtBankruptResp = blockingServiceFacade.bankrupt(suspensionCourtBankruptDto);
    ArgumentCaptor<ProductInstanceBlocksEntity> captor = ArgumentCaptor.captor();
    verify(jooqProductInstanceBlockRepository).save(captor.capture());
    verify(streamingService, times(1)).streamBlocking(any());
    ProductInstanceBlocksEntity savedProductInstanceBlock = captor.getValue();

    validateSuspensionSavedBlock(savedProductInstanceBlock, suspensionCourtBankruptDto.getData().getProductInstanceBlock());
    assertNotNull(suspensionCourtBankruptResp);
  }

  @Test
  @DisplayName("Неуспешное создание блокировки по банкротству, не найден экземпляр продукта")
  public void whenCreateBankruptWithNoProductInstance_thenThrowE1600() throws IOException {
    SuspensionDto suspensionCourtBankruptDto =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/SuspensionRequestDto.json"), SuspensionDto.class);
    when(jooqRegistersRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(any(), eq(true))).thenReturn(accGlobalIdProjection);
    PpsaBusinessException businessServiceException = assertThrows(PpsaBusinessException.class,
        () -> blockingServiceFacade.bankrupt(suspensionCourtBankruptDto));
    verify(streamingService, times(0)).streamBlocking(any());
    assertEquals(1600, businessServiceException.getErrorCode());
    assertEquals("Экземпляр продукта не найден.", businessServiceException.getMessage());
  }

  @Test
  @DisplayName("Успешное изменение блокировки в статусе Activate и с направлением increase")
  public void changeRequestActivatedIncreaseSuccess() throws IOException {
    ChangeReqDto changeReqDto =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/ChangeRequestDtoIncr.json"), ChangeReqDto.class);
    when(jooqRegistersRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(any(), eq(true))).thenReturn(accGlobalIdProjection);
    when(jooqProductInstanceRepository.findByIdWithLock(any())).thenReturn(Optional.of(PRODUCT_INSTANCE));
    when(blockingEventMapper.mapProdInstBlock(any())).thenReturn(new ProductInstanceBlocksEntity());

    when(blockingRequestValidator.validateChangeRequest(any(), any())).thenReturn(new ProductInstanceBlocksEntity()
        .setStatus("Activated")
        .setStartDate(timeService.getCurrentInstant())
        .setBlockGuid(changeReqDto.getData().getProductInstanceBlock().getId())
        .setBlockAmount(BigDecimal.valueOf(15))
    );
    BlockingResponseDto changeResp = blockingServiceFacade.change(changeReqDto);
    ArgumentCaptor<ProductInstanceBlocksEntity> captor = ArgumentCaptor.captor();
    verify(jooqProductInstanceBlockRepository).save(captor.capture());
    verify(streamingService, times(1)).streamBlocking(any());
    ProductInstanceBlocksEntity block = captor.getValue();
    assertEquals("Activated", block.getStatus());

    assertNotNull(changeResp);
  }

  @Test
  @DisplayName("Успешное изменение блокировки в статусе Activate и с направлением decrease")
  public void changeRequestActivatedDecreaseSuccess() throws IOException {
    ChangeReqDto changeReqDto =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/ChangeRequestDtoDecr.json"), ChangeReqDto.class);
    when(jooqRegistersRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(any(), eq(true))).thenReturn(accGlobalIdProjection);

    when(jooqProductInstanceRepository.findByIdWithLock(any())).thenReturn(Optional.of(PRODUCT_INSTANCE));
    when(blockingEventMapper.mapProdInstBlock(any())).thenReturn(new ProductInstanceBlocksEntity());

    when(blockingRequestValidator.validateChangeRequest(any(), any())).thenReturn(new ProductInstanceBlocksEntity()
        .setStatus("Activated")
        .setStartDate(timeService.getCurrentInstant())
        .setBlockGuid(changeReqDto.getData().getProductInstanceBlock().getId())
        .setBlockAmount(BigDecimal.valueOf(15))
    );
    BlockingResponseDto changeResp = blockingServiceFacade.change(changeReqDto);
    ArgumentCaptor<ProductInstanceBlocksEntity> captor = ArgumentCaptor.captor();
    verify(jooqProductInstanceBlockRepository).save(captor.capture());
    verify(streamingService, times(1)).streamBlocking(any());
    ProductInstanceBlocksEntity block = captor.getValue();
    assertEquals("Activated", block.getStatus());

    assertNotNull(changeResp);
  }

  @Test
  @DisplayName("Успешное изменение блокировки в статусе Activate и без направления")
  public void changeRequestActivatedNoDirectionSuccess() throws IOException {
    ChangeReqDto changeReqDto =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/ChangeRequestDtoNoDir.json"), ChangeReqDto.class);
    when(jooqRegistersRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(any(), eq(true))).thenReturn(accGlobalIdProjection);
    when(jooqProductInstanceRepository.findByIdWithLock(any())).thenReturn(Optional.of(PRODUCT_INSTANCE));
    when(blockingEventMapper.mapProdInstBlock(any())).thenReturn(new ProductInstanceBlocksEntity());

    when(blockingRequestValidator.validateChangeRequest(any(), any())).thenReturn(new ProductInstanceBlocksEntity()
        .setStatus("Activated")
        .setStartDate(timeService.getCurrentInstant())
        .setBlockGuid(changeReqDto.getData().getProductInstanceBlock().getId())
        .setBlockAmount(BigDecimal.valueOf(15))
    );
    BlockingResponseDto changeResp = blockingServiceFacade.change(changeReqDto);
    ArgumentCaptor<ProductInstanceBlocksEntity> captor = ArgumentCaptor.captor();
    verify(jooqProductInstanceBlockRepository).save(captor.capture());
    verify(streamingService, times(1)).streamBlocking(any());
    ProductInstanceBlocksEntity block = captor.getValue();
    assertEquals("Activated", block.getStatus());

    assertNotNull(changeResp);
  }

  @Test
  @DisplayName("Успешная отмена тех ареста в статусе Activated")
  public void cancelRequestActivatedSuccess() throws IOException {
    CancelRequestDto cancelRequestDto =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/CancelRequestDto.json"), CancelRequestDto.class);
    when(jooqRegistersRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(any(), eq(true))).thenReturn(accGlobalIdProjection);
    when(jooqProductInstanceRepository.findByIdWithLock(any())).thenReturn(Optional.of(PRODUCT_INSTANCE));
    when(jooqProductInstanceFlagsRepository.findByProduct(any())).thenReturn(PRODUCT_INSTANCE_FLAGS);
    when(blockingEventMapper.mapProdInstBlock(any())).thenReturn(new ProductInstanceBlocksEntity());

    when(blockingRequestValidator.validateCancelRequest(any())).thenReturn(getActivatedBlock(cancelRequestDto));
    BlockingResponseDto cancelResp = blockingServiceFacade.cancel(cancelRequestDto);
    verify(jooqProductInstanceBlockRepository, times(1)).update(any());
    verify(streamingService, times(1)).streamBlocking(any());

    assertNotNull(cancelResp);
  }

  @Test
  @DisplayName("Успешная отмена тех ареста в статусе Closed для закрытого ЭП")
  public void cancelRequestActivatedClosedProductSuccess() throws IOException {
    CancelRequestDto cancelRequestDto =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/CancelRequestDto.json"), CancelRequestDto.class);
    ProductInstanceEntity productInstance = new ProductInstanceEntity();
    productInstance.setId(SOME_PRODUCT_INSTANCE_ID);
    productInstance.setMdmIdOwner("111222333");
    productInstance.setStatus(InstanceStatus.CLOSED);
    when(jooqProductInstanceRepository.findByIdWithLock(any())).thenReturn(Optional.of(PRODUCT_INSTANCE));
    when(jooqProductInstanceFlagsRepository.findByProduct(any())).thenReturn(PRODUCT_INSTANCE_FLAGS);
    when(blockingEventMapper.mapProdInstBlock(any())).thenReturn(new ProductInstanceBlocksEntity());
    when(jooqRegistersRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(any(), eq(true))).thenReturn(accGlobalIdProjection);

    when(blockingRequestValidator.validateCancelRequest(any())).thenReturn(getActivatedBlock(cancelRequestDto));
    BlockingResponseDto cancelResp = blockingServiceFacade.cancel(cancelRequestDto);
    verify(jooqProductInstanceBlockRepository, times(1)).update(any());
    verify(streamingService, times(1)).streamBlocking(any());

    assertNotNull(cancelResp);
  }

  private ProductInstanceBlocksEntity getActivatedBlock(CancelRequestDto cancelRequestDto) {
    return new ProductInstanceBlocksEntity()
        .setStatus("Activated")
        .setStartDate(timeService.getCurrentInstant())
        .setBlockGuid(cancelRequestDto.getData().getProductInstanceBlock().getId())
        .setBlockType(BlockType.TECHARREST_ID_1)
        .setBlockAmount(BigDecimal.valueOf(15));
  }

  private void validateArrestSavedBlock(ProductInstanceBlocksEntity savedBlock, ArrestProductInstanceBlockDto arrestProductInstanceBlockDto) {
    assertEquals(savedBlock.getBlockGuid(), arrestProductInstanceBlockDto.getId());
    assertEquals(savedBlock.getBlockType(), BlockType.valueOf(arrestProductInstanceBlockDto.getType()));
    assertEquals(savedBlock.getBlockKind(), arrestProductInstanceBlockDto.getClassDto());
    assertEquals(savedBlock.getStatus(), "Activated");
    assertEquals(savedBlock.getStartDate(), Instant.parse("2024-05-05T10:00:00Z"));
    assertNull(savedBlock.getEndDate());
    assertEquals(savedBlock.getBlockAmount(), arrestProductInstanceBlockDto.getAmount().getValue());
    assertEquals(savedBlock.getPriority(), arrestProductInstanceBlockDto.getCnt().shortValue());
    assertEquals(savedBlock.getSystem(), arrestProductInstanceBlockDto.getSystem());
    assertEquals(savedBlock.getK1(), arrestProductInstanceBlockDto.getK1());
    assertEquals(savedBlock.getK2(), arrestProductInstanceBlockDto.getK2());
    assertEquals(savedBlock.getK3(), arrestProductInstanceBlockDto.getK3());
    assertEquals(savedBlock.getLwf(), arrestProductInstanceBlockDto.getLwf());
    assertEquals(savedBlock.getFirstBlock(), Instant.parse("2024-05-05T10:00:00Z"));
    assertEquals(savedBlock.getDictCurrencyValue(), arrestProductInstanceBlockDto.getAmount().getCurrency());
    assertEquals(savedBlock.getChangeDate(), Instant.parse("2024-05-05T10:00:00Z"));
    assertEquals(false, savedBlock.getIgnor229fz());
  }

  private void validateTechArrestSavedBlock(ProductInstanceBlocksEntity savedBlock, TechArrestProductInstanceBlockDto arrestProductInstanceBlockDto) {
    assertEquals(savedBlock.getBlockGuid(), arrestProductInstanceBlockDto.getId());
    assertEquals(savedBlock.getBlockType(), BlockType.valueOf(arrestProductInstanceBlockDto.getType()));
    assertEquals(savedBlock.getStatus(), "Activated");
    assertEquals(savedBlock.getStartDate(), Instant.parse("2024-05-05T10:00:00Z"));
    assertNull(savedBlock.getEndDate());
    assertEquals(savedBlock.getBlockAmount(), arrestProductInstanceBlockDto.getAmount().getValue());
    assertEquals(savedBlock.getPriority(), arrestProductInstanceBlockDto.getCnt().shortValue());
    assertEquals(savedBlock.getSystem(), arrestProductInstanceBlockDto.getSystem());
    assertEquals(savedBlock.getK1(), arrestProductInstanceBlockDto.getK1());
    assertEquals(savedBlock.getK2(), arrestProductInstanceBlockDto.getK2());
    assertEquals(savedBlock.getK3(), arrestProductInstanceBlockDto.getK3());
    assertEquals(savedBlock.getLwf(), arrestProductInstanceBlockDto.getLwf());
    assertEquals(savedBlock.getFirstBlock(), Instant.parse("2024-05-05T10:00:00Z"));
    assertEquals(savedBlock.getDictCurrencyValue(), arrestProductInstanceBlockDto.getAmount().getCurrency());
    assertEquals(savedBlock.getChangeDate(), Instant.parse("2024-05-05T10:00:00Z"));
    assertEquals(savedBlock.getDictCurrencyValue(), "RUB");
    assertEquals(false, savedBlock.getIgnor229fz());
  }

  private void validateSuspensionSavedBlock(ProductInstanceBlocksEntity savedBlock, SuspensionCourtBankruptProdInstBlockDto suspensionCourtBankruptProdInstBlockDto) {
    assertEquals(savedBlock.getBlockGuid(), suspensionCourtBankruptProdInstBlockDto.getId());
    assertEquals(savedBlock.getBlockType(), BlockType.valueOf(suspensionCourtBankruptProdInstBlockDto.getType()));
    assertEquals(savedBlock.getStatus(), "Activated");
    assertEquals(savedBlock.getStartDate(), Instant.parse("2024-05-05T10:00:00Z"));
    assertNull(savedBlock.getEndDate());
    assertEquals(savedBlock.getSystem(), suspensionCourtBankruptProdInstBlockDto.getSystem());
    assertEquals(savedBlock.getFirstBlock(), Instant.parse("2024-05-05T10:00:00Z"));
    assertEquals(savedBlock.getChangeDate(), Instant.parse("2024-05-05T10:00:00Z"));
    assertEquals(savedBlock.getDictCurrencyValue(), "RUB");
  }

  private void validateBlocksChangedActivateDecrease(List<ProductInstanceBlocksEntity> blocks) {
    ProductInstanceBlocksEntity newActivatedBlock = blocks.get(0);
    ProductInstanceBlocksEntity closedBlock = blocks.get(1);
    assertEquals("Activated", newActivatedBlock.getStatus());
    assertNull(newActivatedBlock.getEndDate());
    assertEquals("Closed", closedBlock.getStatus());
    assertNotNull(closedBlock.getEndDate());
    assertEquals(BigDecimal.valueOf(13).setScale(2, RoundingMode.HALF_UP), newActivatedBlock.getBlockAmount());
  }

  private void validateBlocksChangedActivateNoDir(List<ProductInstanceBlocksEntity> blocks) {
    ProductInstanceBlocksEntity newActivatedBlock = blocks.get(0);
    ProductInstanceBlocksEntity closedBlock = blocks.get(1);
    assertEquals("Activated", newActivatedBlock.getStatus());
    assertNull(newActivatedBlock.getEndDate());
    assertEquals("Closed", closedBlock.getStatus());
    assertNotNull(closedBlock.getEndDate());
    assertEquals(BigDecimal.valueOf(2).setScale(2, RoundingMode.HALF_UP), newActivatedBlock.getBlockAmount());
  }

  @Configuration
  @Import(TimeTestConfiguration.class)
  static class Config {

    @Bean
    BlockingProcessingService createBlockingServiceFacade(
        JooqProductInstanceRepository jooqProductInstanceRepository,
        BlockingService blockingService,
        CreateProductDbService createProductDbService,
        EtagService etagService
    ) {
      return new BlockingProcessingService(jooqProductInstanceRepository, blockingService, createProductDbService, etagService);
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
