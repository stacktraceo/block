package ru.vtb.rtls.ppsa.block.service.api.dkkfm;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.SneakyThrows;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.invocation.InvocationOnMock;
import org.mockito.stubbing.Answer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.validation.Validator;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import ru.vtb.ppsa.block.model.dto.base.BalanceType;
import ru.vtb.ppsa.block.model.dto.base.BlockingStatus;
import ru.vtb.ppsa.block.model.dto.base.BusinessEvent;
import ru.vtb.ppsa.block.model.dto.base.StreamEventTypeEnum;
import ru.vtb.rtls.common.audit.service.SingleMessageAuditService;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;
import ru.vtb.rtls.ppsa.block.service.api.configuration.properties.DkkfmProperties;
import ru.vtb.rtls.ppsa.block.service.api.configuration.TimeTestConfiguration;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.AccountDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.CardDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.DkkfmRequestDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.DkkfmResponseDataDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.DkkfmResponseDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.ProductDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.RequestDetailsDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.enums.BlockType;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.enums.RequestType;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.enums.ResponseResultType;
import ru.vtb.rtls.ppsa.block.service.api.exception.DkkfmDtoValidationException;
import ru.vtb.rtls.ppsa.block.service.api.kafka.DkkfmKafkaListener;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqOperationsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockFlagsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqRegistersRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqRegistersValueRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.projection.BalanceProjection;
import ru.vtb.rtls.ppsa.block.service.api.service.BlockingService;
import ru.vtb.rtls.ppsa.block.service.api.service.dkkfm.DkkfmBlockingService;
import ru.vtb.rtls.ppsa.block.service.api.service.dkkfm.DkkfmBlockingServiceFacade;
import ru.vtb.rtls.ppsa.block.service.api.service.validator.ValidationService;
import ru.vtb.rtls.ppsa.block.service.api.streaming.PrpProductStreamingService;
import ru.vtb.rtls.ppsa.block.service.api.streaming.PrpStreamService;
import ru.vtb.rtls.ppsa.block.service.api.utils.ObjectUtils;
import ru.vtb.rtls.ppsa.dbmodel.enums.InstanceStatus;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceBlocksEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceFlagsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegistersEntity;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static ru.vtb.ppsa.block.model.dto.base.BlockingStatus.CLOSED;
import static ru.vtb.rtls.ppsa.block.service.api.dkkfm.DkkfmBlockingServiceTestDataHelper.getDkkfmRequestDto;
import static ru.vtb.rtls.ppsa.block.service.api.dkkfm.DkkfmBlockingServiceTestDataHelper.getProductDto;
import static ru.vtb.rtls.ppsa.block.service.api.dkkfm.DkkfmBlockingServiceTestDataHelper.getProductInstance;
import static ru.vtb.rtls.ppsa.block.service.api.dkkfm.DkkfmBlockingServiceTestDataHelper.getProductInstanceBlock;
import static ru.vtb.rtls.ppsa.block.service.api.dkkfm.DkkfmBlockingServiceTestDataHelper.getProductInstanceRegister;
import static ru.vtb.rtls.ppsa.block.service.api.dkkfm.DkkfmBlockingServiceTestDataHelper.getRequestDetailsDto;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E1601;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E905;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E918;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E919;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constants.Systems.FMBS;

/**
 * Легковесный тест для тестирования бизнес-логики без учета БД.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = DkkfmBlockingServiceTest.Config.class)
@TestPropertySource(properties = {"app.streaming-mode.strategy = remote}"})
public class DkkfmBlockingServiceTest {

  private static final String RESPONSE_TOPIC = "from-ppsa-createBlockResponse-to-1689";
  @Captor
  private ArgumentCaptor<ProductInstanceBlocksEntity> blockArgumentCaptor;

  @Captor
  private ArgumentCaptor<String> responseDtoStrCaptor;

  @Captor
  private ArgumentCaptor<ProductInstanceFlagsEntity> productInstancesFlagCaptor;

  @Captor
  private ArgumentCaptor<String> topicCaptor;

  @Captor
  private ArgumentCaptor<StreamEventTypeEnum> streamEventTypeCaptor;

  @Captor
  private ArgumentCaptor<Object> streamDataCaptor;
  @Captor
  private ArgumentCaptor<BusinessEvent> streamBusinessEventCaptor;

  @MockBean
  private JooqProductInstanceRepository productInstanceRepository;
  @MockBean
  private JooqProductInstanceBlockRepository blockRepository;
  @MockBean
  private JooqProductInstanceBlockFlagsRepository blockFlagsRepository;
  @MockBean
  private JooqOperationsRepository operationRepository;
  @MockBean
  private JooqRegistersValueRepository balanceDao;
  @MockBean
  private JooqRegistersRepository productInstanceRegisterRepository;
  @MockBean
  private PrpProductStreamingService prpProductStreamingService;
  @MockBean
  private PrpStreamService prpStreamService;
  @MockBean
  private BlockingService blockingService;
  @MockBean
  private SingleMessageAuditService singleMessageAuditService;


  @Autowired
  private TimeService timeService;
  @Autowired
  private DkkfmBlockingServiceFacade serviceFacade;
  @SpyBean
  private DkkfmBlockingService dkkfmBlockingService;
  @Autowired
  private ObjectMapper objectMapper;

  @Autowired
  private DkkfmKafkaListener kafkaListener;

  @Nested
  @DisplayName("Блокировка")
  class Blocking {

    @Test
    @DisplayName("Попытка блокировки закрытого продукта")
    public void whenBlockingClosedProductInstance_thenThrowException() throws Exception {
      // Prepare
      UUID productId = UUID.randomUUID();
      Instant requestDate = timeService.getCurrentInstant();

      ProductDto expectedProductDto = getProductDto(productId);

      BlockType blockType = BlockType.HARDDT;
      RequestDetailsDto requestDetailsDto = getRequestDetailsDto(RequestType.BLOCK, blockType, requestDate);
      DkkfmRequestDto requestDto = getDkkfmRequestDto(List.of(expectedProductDto), requestDetailsDto);
      ProductInstanceEntity productInstance = getProductInstance(productId, InstanceStatus.CLOSED);

      when(productInstanceRepository.findById(productId)).thenReturn(Optional.of(productInstance));
      when(operationRepository.findLatestOperationWithStatus(any(), any()))
          .thenReturn(timeService.toInstant(LocalDate.of(2023, 1, 1)));

      DkkfmResponseDataDto responseDto = dkkfmBlockingService.handleBlockChange(requestDto);
      List<ProductDto> products = responseDto.getDkkfmResponseDto().getProducts();
      assertThat(products).hasSize(1);

      // Первый экземпляр не валидный
      ProductDto invalidProduct = products.get(0);
      assertEquals(ResponseResultType.ERROR, invalidProduct.getBlockResult());
      assertEquals(E1601.message(), invalidProduct.getErrorDescription());
      assertThat(invalidProduct.getBlockDate()).isEqualTo(timeService.getCurrentInstant());
    }

    @Test
    @DisplayName("Ничего не делаем, когда в БД есть существующая блокировка с changeDate > requestDate")
    public void whenBlockingActionAndExistsBlockWithChangeDateMoreThanRequestDate_thenSuccess() throws Exception {
      // Prepare
      UUID productId = UUID.randomUUID();
      Instant requestDate = timeService.getCurrentInstant();

      ProductDto expectedProductDto = getProductDto(productId);

      BlockType blockType = BlockType.HARDDT;
      RequestDetailsDto requestDetailsDto = getRequestDetailsDto(RequestType.BLOCK, blockType, requestDate);
      DkkfmRequestDto requestDto = getDkkfmRequestDto(List.of(expectedProductDto), requestDetailsDto);
      ProductInstanceEntity productInstance = getProductInstance(productId, InstanceStatus.ACTIVATED);
      RegistersEntity register = getProductInstanceRegister(productInstance);

      ProductInstanceBlocksEntity block = getProductInstanceBlock(
              productInstance,
              blockType,
              requestDate.plusSeconds(60 * 60 * 2),
              BlockingStatus.ACTIVATED);
      block.setBlockGuid(UUID.fromString(expectedProductDto.getBlockId()));

      ProductInstanceFlagsEntity mockedFlag = new ProductInstanceFlagsEntity();
      mockedFlag.setHasLock(0);

      when(blockFlagsRepository.getByProductInstanceId(any())).thenReturn(mockedFlag);
      when(productInstanceRepository.findById(productId)).thenReturn(Optional.of(productInstance));
      when(productInstanceRegisterRepository.findByProductInstanceIdAndIsMainIsTrueAndEndDateIsNull(productId)).thenReturn(register);
      when(blockRepository.findMostRecentBlockByBlockGuid(expectedProductDto.getBlockId())).thenReturn(block);
      when(operationRepository.findLatestOperationWithStatus(any(), any())).thenReturn(timeService.toInstant(LocalDate.of(2023, 1, 1)));

      serviceFacade.processRequest(requestDto);

      verify(blockRepository, times(0)).save(blockArgumentCaptor.capture());
      verify(prpProductStreamingService, times(1)).sendEvent(any(), responseDtoStrCaptor.capture(), any(), topicCaptor.capture(), any());

      // verify message in pubsub_outbox
      assertThat(topicCaptor.getValue()).isEqualTo(RESPONSE_TOPIC);

      DkkfmResponseDto responseDto = objectMapper.readValue(responseDtoStrCaptor.getValue(), DkkfmResponseDto.class);

      //Проверяем productDto
      assertThat(responseDto.getProducts()).hasSize(1);

      // Первый экземпляр валидный
      ProductDto validProduct = responseDto.getProducts().get(0);
      assertThat(validProduct.getBlockResult()).isEqualTo(ResponseResultType.SUCCESS);
      assertThat(validProduct.getAccountId()).isEqualTo(register.getAccGlobalId().toString());
      assertThat(validProduct.getAccountNumber()).isEqualTo(register.getAccNumber());
      assertThat(validProduct.getProductNumber()).isEqualTo(expectedProductDto.getProductNumber());
    }

    @Test
    @DisplayName("Неподдерживаемый тип блокировки ЗСК, то выдаем ошибку")
    public void whenBlockingActionAndUnsupportedBlockingType_thenError() throws Exception {
      // Prepare
      UUID productId = UUID.randomUUID();
      Instant requestDate = timeService.getCurrentInstant();

      ProductDto validProductDto = getProductDto(productId);

      BlockType blockType = BlockType.KYCDT;
      RequestDetailsDto requestDetailsDto = getRequestDetailsDto(RequestType.BLOCK, blockType, requestDate);
      DkkfmRequestDto requestDto = getDkkfmRequestDto(List.of(validProductDto), requestDetailsDto);
      ProductInstanceEntity productInstance = getProductInstance(productId, InstanceStatus.ACTIVATED);

      ProductInstanceBlocksEntity block = getProductInstanceBlock(
              productInstance,
              blockType,
              requestDate.plusSeconds(60 * 60 * 2),
              BlockingStatus.ACTIVATED);

      when(productInstanceRepository.findById(productId)).thenReturn(Optional.of(productInstance));

      when(blockRepository.findMostRecentBlockByBlockGuid(validProductDto.getBlockId())).thenReturn(block);

      serviceFacade.processRequest(requestDto);

      verify(blockRepository, times(0)).save(blockArgumentCaptor.capture());
      verify(prpProductStreamingService, times(1)).sendEvent(any(), responseDtoStrCaptor.capture(), any(), topicCaptor.capture(), any());
      verify(prpStreamService, times(0)).prpStreaming(any(), any(), any());

      // verify message in pubsub_outbox
      assertEquals(RESPONSE_TOPIC, topicCaptor.getValue());

      DkkfmResponseDto responseDto = objectMapper.readValue(responseDtoStrCaptor.getValue(), DkkfmResponseDto.class);

      //Проверяем productDto
      assertEquals(1, responseDto.getProducts().size());

      // Первый экземпляр не валидный
      ProductDto invalidProduct = responseDto.getProducts().get(0);
      assertEquals(ResponseResultType.ERROR, invalidProduct.getBlockResult());
      assertEquals(E919.message(), invalidProduct.getErrorDescription());
      assertThat(invalidProduct.getBlockDate()).isEqualTo(timeService.getCurrentInstant());
    }

    @Test
    @DisplayName("Закрываем существующую блокировку у которой changeDate <= requestDate и создаем новую при переоткрытии " +
            "существующей блокировки ")
    public void whenBlockingActionAndReopeningExistingBlock_thenUpdateChangeDateOnExistingBlackAndOpenNewActive() throws Exception {
      // Prepare
      UUID productId = UUID.randomUUID();
      Instant requestDate = timeService.getCurrentInstant();

      ProductDto validProductDto = getProductDto(productId);

      BlockType blockType = BlockType.HARDDT;
      RequestDetailsDto requestDetailsDto = getRequestDetailsDto(RequestType.BLOCK, blockType, requestDate);
      DkkfmRequestDto requestDto = getDkkfmRequestDto(List.of(validProductDto), requestDetailsDto);
      ProductInstanceEntity productInstance = getProductInstance(productId, InstanceStatus.ACTIVATED);
      RegistersEntity register = getProductInstanceRegister(productInstance);

      ProductInstanceBlocksEntity block = getProductInstanceBlock(
              productInstance,
              blockType,
              requestDate.minusSeconds(60 * 60 * 2),
              CLOSED);

      ProductInstanceFlagsEntity mockedFlag = new ProductInstanceFlagsEntity();
      mockedFlag.setHasLock(0);

      when(blockFlagsRepository.getByProductInstanceId(any())).thenReturn(mockedFlag);
      when(productInstanceRegisterRepository.findByProductInstanceIdAndIsMainIsTrueAndEndDateIsNull(productId)).thenReturn(register);
      when(productInstanceRepository.findById(productId)).thenReturn(Optional.of(productInstance));

      when(blockRepository.findMostRecentBlockByBlockGuid(validProductDto.getBlockId())).thenReturn(block);
      when(operationRepository.findLatestOperationWithStatus(any(), any())).thenReturn(timeService.toInstant(LocalDate.of(2023, 1, 1)));

      serviceFacade.processRequest(requestDto);

      verify(blockRepository, times(2)).save(blockArgumentCaptor.capture());
      verify(prpProductStreamingService, times(1)).sendEvent(any(), responseDtoStrCaptor.capture(), any(), topicCaptor.capture(), any());

      // Verify
      List<ProductInstanceBlocksEntity> allValues = blockArgumentCaptor.getAllValues();

      //Verify saved blocks
      ProductInstanceBlocksEntity existingBlock = allValues.get(0);
      assertThat(existingBlock.getId()).isEqualTo(block.getId());
      assertThat(existingBlock.getStatus()).isEqualTo(CLOSED.getName());
      assertThat(existingBlock.getChangeDate()).isEqualTo(requestDate);
      assertThat(existingBlock.getEndDate()).isEqualTo(timeService.getCurrentInstant());

      ProductInstanceBlocksEntity newBlock = allValues.get(1);
      assertThat(newBlock.getStatus()).isEqualTo(BlockingStatus.ACTIVATED.getName());
      assertThat(newBlock.getChangeDate()).isEqualTo(requestDate);

      validateSuccessResult(productInstance);
    }

    @Test
    @DisplayName("Закрываем существующую блокировку у которой changeDate <= requestDate и создаем новую при изменении типа " +
            "блокировки")
    public void whenBlockingActionAndChangingTypeOfExistingBlock_thenChangeDateAndCloseExistingBlockAndOpenNewActive() throws Exception {
      // Prepare
      UUID productId = UUID.randomUUID();
      Instant requestDate = timeService.getCurrentInstant();

      ProductDto validProductDto = getProductDto(productId);

      BlockType blockType = BlockType.HARDDT;
      RequestDetailsDto requestDetailsDto = getRequestDetailsDto(RequestType.BLOCK, blockType, requestDate);
      DkkfmRequestDto requestDto = getDkkfmRequestDto(List.of(validProductDto), requestDetailsDto);
      ProductInstanceEntity productInstance = getProductInstance(productId, InstanceStatus.ACTIVATED);
      RegistersEntity register = getProductInstanceRegister(productInstance);

      ProductInstanceBlocksEntity block = getProductInstanceBlock(
              productInstance,
              BlockType.SOFTDT,
              requestDate.minusSeconds(60 * 60 * 2),
              BlockingStatus.ACTIVATED);

      List<ProductInstanceFlagsEntity> mockedFlag = List.of(
              new ProductInstanceFlagsEntity().setHasLock(1),
              new ProductInstanceFlagsEntity().setHasLock(0));

      // Make sure method returns different objects
      AtomicBoolean isFirstCall = new AtomicBoolean(true);
      when(blockFlagsRepository.getByProductInstanceId(any())).thenAnswer((answer) -> {
        ProductInstanceFlagsEntity flag;
        if (isFirstCall.get()) {
          isFirstCall.set(false);
          flag = mockedFlag.get(0);
        } else {
          flag = mockedFlag.get(1);
        }
        return flag;
      });

      when(productInstanceRegisterRepository.findByProductInstanceIdAndIsMainIsTrueAndEndDateIsNull(productId)).thenReturn(register);
      when(productInstanceRepository.findById(productId)).thenReturn(Optional.of(productInstance));

      when(blockRepository.findMostRecentBlockByBlockGuid(validProductDto.getBlockId())).thenReturn(block);
      when(operationRepository.findLatestOperationWithStatus(any(), any())).thenReturn(timeService.toInstant(LocalDate.of(2023, 1, 1)));

      serviceFacade.processRequest(requestDto);

      verify(blockRepository, times(2)).save(blockArgumentCaptor.capture());
      verify(prpProductStreamingService, times(1)).sendEvent(any(), responseDtoStrCaptor.capture(), any(), topicCaptor.capture(), any());
      verify(blockFlagsRepository, times(2)).save(productInstancesFlagCaptor.capture());

      // Verify
      List<ProductInstanceBlocksEntity> allValues = blockArgumentCaptor.getAllValues();

      //Verify saved blocks
      ProductInstanceBlocksEntity existingBlock = allValues.get(0);
      assertThat(existingBlock.getId()).isEqualTo(block.getId());
      assertThat(existingBlock.getStatus()).isEqualTo(CLOSED.getName());
      assertThat(existingBlock.getBlockType()).isEqualTo(block.getBlockType());
      assertThat(existingBlock.getChangeDate()).isEqualTo(requestDate);
      assertThat(existingBlock.getEndDate()).isEqualTo(timeService.getCurrentInstant());

      ProductInstanceBlocksEntity newBlock = allValues.get(1);
      assertThat(newBlock.getStatus()).isEqualTo(BlockingStatus.ACTIVATED.getName());
      assertThat(newBlock.getBlockType()).isEqualTo(blockType.name());
      assertThat(newBlock.getChangeDate()).isEqualTo(requestDate);

      validateSuccessResultOnBlockRecreation(productInstance);
    }

    @Nested
    @DisplayName("BLOCK_SUM_DT tests")
    class BlockSumDtTypeTests {

      @ParameterizedTest
      @MethodSource("blockAmountProvider")
      @DisplayName("Сумма блокировки не задана или не больше нуля")
      public void whenBlockAmountIsNotValid_thenError(BigDecimal blockAmount) throws Exception {
        // Prepare
        UUID productId = UUID.randomUUID();
        Instant requestDate = timeService.getCurrentInstant();

        ProductDto validProductDto = getProductDto(productId);

        BlockType blockType = BlockType.BLOCK_SUM_DT;
        RequestDetailsDto requestDetailsDto = getRequestDetailsDto(RequestType.BLOCK, blockType, requestDate);
        DkkfmRequestDto requestDto = getDkkfmRequestDto(List.of(validProductDto), requestDetailsDto);
        requestDto.getRequest().setBlockAmount(blockAmount);

        serviceFacade.processRequest(requestDto);

        verify(blockRepository, times(0)).save(blockArgumentCaptor.capture());
        verify(prpProductStreamingService, times(1)).sendEvent(any(), responseDtoStrCaptor.capture(), any(), topicCaptor.capture(), any());
        verify(prpStreamService, times(0)).prpStreaming(any(), any(), any());

        // verify message in pubsub_outbox
        assertEquals(RESPONSE_TOPIC, topicCaptor.getValue());

        DkkfmResponseDto responseDto = objectMapper.readValue(responseDtoStrCaptor.getValue(), DkkfmResponseDto.class);

        //Проверяем productDto
        assertEquals(1, responseDto.getProducts().size());

        // Первый экземпляр не валидный
        ProductDto invalidProduct = responseDto.getProducts().get(0);
        assertThat(invalidProduct.getBlockResult()).isEqualTo(ResponseResultType.ERROR);
        assertThat(invalidProduct.getErrorDescription()).isEqualTo(E905.message());
        assertThat(invalidProduct.getBlockDate()).isEqualTo(timeService.getCurrentInstant());
      }

      @Test
      @DisplayName("Закрываем существующую блокировку у которой changeDate <= requestDate и создаем новую при изменении суммы блокировки ")
      public void whenChangingBLockAmountOfExistingBlock_thenChangeDateAndCloseExistingBlockAndOpenNewActive() throws Exception {
        // Prepare
        UUID productId = UUID.randomUUID();
        Instant requestDate = timeService.getCurrentInstant();

        ProductDto validProductDto = getProductDto(productId);

        BlockType blockType = BlockType.BLOCK_SUM_DT;
        double expectedBlockAmount = 1000.0;
        RequestDetailsDto requestDetailsDto = getRequestDetailsDto(RequestType.BLOCK, blockType, requestDate);
        DkkfmRequestDto requestDto = getDkkfmRequestDto(List.of(validProductDto), requestDetailsDto);
        requestDto.getRequest().setBlockAmount(BigDecimal.valueOf(expectedBlockAmount));

        ProductInstanceEntity productInstance = getProductInstance(productId, InstanceStatus.ACTIVATED);
        RegistersEntity register = getProductInstanceRegister(productInstance);

        ProductInstanceBlocksEntity block = getProductInstanceBlock(
                productInstance,
                BlockType.SOFTDT,
                requestDate.minusSeconds(60 * 60 * 2),
                BlockingStatus.ACTIVATED);
        block.setBlockAmount(BigDecimal.TEN);

        List<ProductInstanceFlagsEntity> mockedFlag = List.of(
                new ProductInstanceFlagsEntity().setHasBlock(1).setHasHold(BigDecimal.valueOf(400)),
                new ProductInstanceFlagsEntity().setHasBlock(0).setHasHold(BigDecimal.valueOf(400)));

        // Make sure method returns different objects
        AtomicBoolean isFirstCall = new AtomicBoolean(true);
        when(blockFlagsRepository.getByProductInstanceId(any())).thenAnswer((answer) -> {
          ProductInstanceFlagsEntity flag;
          if (isFirstCall.get()) {
            isFirstCall.set(false);
            flag = mockedFlag.get(0);
          } else {
            flag = mockedFlag.get(1);
          }
          return flag;
        });

        BalanceProjection balanceProjection = new BalanceProjection(null, productId, BigDecimal.valueOf(1000));

        when(productInstanceRegisterRepository.findByProductInstanceIdAndIsMainIsTrueAndEndDateIsNull(productId)).thenReturn(register);
        when(productInstanceRepository.findById(productId)).thenReturn(Optional.of(productInstance));
        when(blockRepository.findMostRecentBlockByBlockGuid(validProductDto.getBlockId())).thenReturn(block);
        when(balanceDao.findLatestMainRegisterBalanceByType(productId, BalanceType.CURRENT.name())).thenReturn(Optional.of(balanceProjection));
        when(operationRepository.findLatestOperationWithStatus(any(), any())).thenReturn(timeService.toInstant(LocalDate.of(2023, 1, 1)));

        ResultCaptor<DkkfmResponseDataDto> resultCaptor = new ResultCaptor<>();
        doAnswer(resultCaptor).when(dkkfmBlockingService).handleBlockChange(requestDto);

        serviceFacade.processRequest(requestDto);

        verify(blockRepository, times(2)).save(blockArgumentCaptor.capture());
        verify(prpProductStreamingService, times(1)).sendEvent(any(), responseDtoStrCaptor.capture(), any(), topicCaptor.capture(), any());
        verify(blockFlagsRepository, times(2)).save(productInstancesFlagCaptor.capture());
        verify(dkkfmBlockingService, times(1)).handleBlockChange(requestDto);

        // Verify
        List<ProductInstanceBlocksEntity> allValues = blockArgumentCaptor.getAllValues();

        //Verify saved blocks
        ProductInstanceBlocksEntity existingBlock = allValues.get(0);
        assertThat(existingBlock.getId()).isEqualTo(block.getId());
        assertThat(existingBlock.getStatus()).isEqualTo(CLOSED.getName());
        assertThat(existingBlock.getBlockType()).isEqualTo(block.getBlockType());
        assertThat(existingBlock.getChangeDate()).isEqualTo(requestDate);
        assertThat(existingBlock.getEndDate()).isEqualTo(timeService.getCurrentInstant());

        ProductInstanceBlocksEntity newBlock = allValues.get(1);
        assertThat(newBlock.getStatus()).isEqualTo(BlockingStatus.ACTIVATED.getName());
        assertThat(newBlock.getBlockType()).isEqualTo(blockType.name());
        assertThat(newBlock.getChangeDate()).isEqualTo(requestDate);
        assertThat(newBlock.getBlockAmount().doubleValue()).isEqualTo(expectedBlockAmount);

        // Verify flag in productInstancesFlag
        List<ProductInstanceFlagsEntity> flags = productInstancesFlagCaptor.getAllValues();
        assertThat(flags.get(0).getHasBlock()).isEqualTo(0);
        assertThat(flags.get(1).getHasBlock()).isEqualTo(1);
        validateSuccessResult(productInstance);

        // Verify result
        DkkfmResponseDataDto responseDataDto = resultCaptor.getResult();
        DkkfmResponseDto dkkfmResponse = responseDataDto.getDkkfmResponseDto();
        ProductDto productDto = dkkfmResponse.getProducts().get(0);
        assertThat(productDto.getCurrencyAmount()).isEqualByComparingTo("600");
      }


      private static Stream<BigDecimal> blockAmountProvider() {
        return Stream.of(
                null,
                BigDecimal.valueOf(-10),
                BigDecimal.ZERO
        );
      }
    }

    private void validateSuccessResultOnBlockRecreation(ProductInstanceEntity productInstance) {
      // Verify flag in productInstancesFlag
      List<ProductInstanceFlagsEntity> flags = productInstancesFlagCaptor.getAllValues();
      assertThat(flags.get(0).getHasLock()).isEqualTo(0);
      assertThat(flags.get(1).getHasLock()).isEqualTo(1);
      validateSuccessResult(productInstance);
    }

    @SneakyThrows
    private void validateSuccessResult(ProductInstanceEntity productInstance) {
      // verify message in pubsub_outbox
      assertThat(topicCaptor.getValue()).isEqualTo(RESPONSE_TOPIC);

      DkkfmResponseDto responseDto = objectMapper.readValue(responseDtoStrCaptor.getValue(), DkkfmResponseDto.class);

      //Проверяем productDto
      assertThat(responseDto.getProducts()).hasSize(1);

      // Первый экземпляр валидный
      ProductDto validProduct = responseDto.getProducts().get(0);
      assertThat(validProduct.getBlockResult()).isEqualTo(ResponseResultType.SUCCESS);
    }
  }

  @Nested
  @DisplayName("Разблокировка")
  class Unblocking {
    @Test
    @DisplayName("Закрытие существующей блокировки с проставлением changeDate, когда в БД есть активная блокировка с " +
        "changeDate <= requestDate")
    public void whenUnblockingActionAndExistsBlockWithChangeDateLessOrEqualsThanRequestDateAndItIsActive_thenCloseBlock() throws Exception {
      // Prepare
      UUID productId = UUID.randomUUID();
      Instant now = timeService.getCurrentInstant();
      Instant requestDate = now.plusSeconds(60 * 60 * 3);

      ProductDto validProductDto = getProductDto(productId);

      BlockType blockType = BlockType.HARDDT;
      RequestDetailsDto requestDetailsDto = getRequestDetailsDto(RequestType.UNBLOCK, blockType, requestDate);
      DkkfmRequestDto requestDto = getDkkfmRequestDto(List.of(validProductDto), requestDetailsDto);
      ProductInstanceEntity productInstance = getProductInstance(productId, InstanceStatus.ACTIVATED);

      ProductInstanceBlocksEntity block = getProductInstanceBlock(
          productInstance,
          blockType,
          requestDate.minusSeconds(60 * 60 * 2),
          BlockingStatus.ACTIVATED);

      ProductInstanceFlagsEntity mockedFlag = new ProductInstanceFlagsEntity();
      mockedFlag.setHasBlock(1);
      mockedFlag.setHasLock(1);

      when(blockFlagsRepository.getByProductInstanceId(any())).thenReturn(mockedFlag);
      when(productInstanceRepository.findById(productId)).thenReturn(Optional.of(productInstance));
      when(blockRepository.findMostRecentBlockByBlockGuid(validProductDto.getBlockId())).thenReturn(block);
      when(operationRepository.findLatestOperationWithStatus(any(), any())).thenReturn(timeService.toInstant(LocalDate.of(2023, 1, 1)));

      serviceFacade.processRequest(requestDto);

      verify(blockRepository, times(1)).save(blockArgumentCaptor.capture());
      verify(prpProductStreamingService, times(1)).sendEvent(any(), responseDtoStrCaptor.capture(), any(), topicCaptor.capture(), any());
      verify(blockFlagsRepository, times(1)).save(productInstancesFlagCaptor.capture());

      // Verify
      List<ProductInstanceBlocksEntity> allValues = blockArgumentCaptor.getAllValues();
      ProductInstanceBlocksEntity existingBlock = allValues.get(0);

      assertEquals(CLOSED.getName(), existingBlock.getStatus());
      assertEquals(now, existingBlock.getEndDate());
      assertEquals(requestDate, existingBlock.getChangeDate());

      // Verify flag in productInstancesFlag
      ProductInstanceFlagsEntity flag = productInstancesFlagCaptor.getValue();
      assertThat(flag.getHasLock()).isEqualTo(0);

      // verify message in pubsub_outbox
      assertEquals(RESPONSE_TOPIC, topicCaptor.getValue());

      DkkfmResponseDto responseDto = objectMapper.readValue(responseDtoStrCaptor.getValue(), DkkfmResponseDto.class);

      // Проверяем productDto
      assertEquals(1, responseDto.getProducts().size());
      // Первый экземпляр валидный
      ProductDto validProduct = responseDto.getProducts().get(0);
      assertEquals(ResponseResultType.SUCCESS, validProduct.getBlockResult());
    }

    @Test
    @DisplayName("Закрытие существующей блокировки с проставлением changeDate, когда в БД есть закрытая блокировка с " +
        "changeDate <= requestDate")
    public void whenUnblockingActionAndExistsBlockWithChangeDateLessOrEqualsThanRequestDateAndItIsClosed_thenCloseBlock() throws Exception {
      // Prepare
      UUID productId = UUID.randomUUID();
      Instant now = timeService.getCurrentInstant();
      Instant requestDate = now.plusSeconds(60 * 60 * 3);

      ProductDto validProductDto = getProductDto(productId);

      BlockType blockType = BlockType.HARDDT;
      RequestDetailsDto requestDetailsDto = getRequestDetailsDto(RequestType.UNBLOCK, blockType, requestDate);
      DkkfmRequestDto requestDto = getDkkfmRequestDto(List.of(validProductDto), requestDetailsDto);
      ProductInstanceEntity productInstance = getProductInstance(productId, InstanceStatus.ACTIVATED);

      ProductInstanceBlocksEntity block = getProductInstanceBlock(
          productInstance,
          blockType,
          requestDate.minusSeconds(60 * 60 * 2),
          CLOSED);


      int expectedHasLock = 1;
      ProductInstanceFlagsEntity mockedFlag = new ProductInstanceFlagsEntity();
      mockedFlag.setHasLock(expectedHasLock);

      when(blockFlagsRepository.getByProductInstanceId(any())).thenReturn(mockedFlag);
      when(productInstanceRepository.findById(productId)).thenReturn(Optional.of(productInstance));
      when(blockRepository.findMostRecentBlockByBlockGuid(validProductDto.getBlockId())).thenReturn(block);
      when(operationRepository.findLatestOperationWithStatus(any(), any())).thenReturn(timeService.toInstant(LocalDate.of(2023, 1, 1)));

      serviceFacade.processRequest(requestDto);

      verify(blockRepository, times(1)).save(blockArgumentCaptor.capture());
      verify(prpProductStreamingService, times(1)).sendEvent(any(), responseDtoStrCaptor.capture(), any(), topicCaptor.capture(), any());
      verify(blockFlagsRepository, times(0)).save(productInstancesFlagCaptor.capture());

      // Verify
      List<ProductInstanceBlocksEntity> allValues = blockArgumentCaptor.getAllValues();
      ProductInstanceBlocksEntity existingBlock = allValues.get(0);

      assertEquals(CLOSED.getName(), existingBlock.getStatus());
      assertEquals(now, existingBlock.getEndDate());
      assertEquals(requestDate, existingBlock.getChangeDate());

      // Verify flag in productInstancesFlag
      // no need to verify productInstancesFlag here since verify(productInstancesFlagRepository, times(0)) takes care of it

      // verify message in pubsub_outbox
      assertEquals(RESPONSE_TOPIC, topicCaptor.getValue());

      DkkfmResponseDto responseDto = objectMapper.readValue(responseDtoStrCaptor.getValue(), DkkfmResponseDto.class);

      // Проверяем productDto
      assertEquals(1, responseDto.getProducts().size());
      // Первый экземпляр валидный
      ProductDto validProduct = responseDto.getProducts().get(0);
      assertEquals(ResponseResultType.SUCCESS, validProduct.getBlockResult());
    }

    @Test
    @DisplayName("Никаких изменений не делаем, если есть существующая блокировка с changeDate > requestDate")
    public void whenUnblockingActionAndExistsBlockWithChangeDateMoreThanRequestDate_thenDoNothing() throws Exception {
      // Prepare
      UUID productId = UUID.randomUUID();
      Instant now = timeService.getCurrentInstant();
      Instant requestDate = now.plusSeconds(60 * 60 * 3);

      ProductDto validProductDto = getProductDto(productId);

      BlockType blockType = BlockType.HARDDT;
      RequestDetailsDto requestDetailsDto = getRequestDetailsDto(RequestType.UNBLOCK, blockType, requestDate);
      DkkfmRequestDto requestDto = getDkkfmRequestDto(List.of(validProductDto), requestDetailsDto);
      ProductInstanceEntity productInstance = getProductInstance(productId, InstanceStatus.ACTIVATED);

      ProductInstanceBlocksEntity block = getProductInstanceBlock(
          productInstance,
          blockType,
          requestDate.plusSeconds(60 * 60 * 2),
          CLOSED);

      ProductInstanceFlagsEntity mockedFlag = new ProductInstanceFlagsEntity();
      mockedFlag.setHasLock(0);

      when(blockFlagsRepository.getByProductInstanceId(any())).thenReturn(mockedFlag);
      when(productInstanceRepository.findById(productId)).thenReturn(Optional.of(productInstance));
      when(blockRepository.findMostRecentBlockByBlockGuid(validProductDto.getBlockId())).thenReturn(block);
      when(operationRepository.findLatestOperationWithStatus(any(), any())).thenReturn(timeService.toInstant(LocalDate.of(2023, 1, 1)));

      serviceFacade.processRequest(requestDto);

      verify(blockRepository, times(0)).save(blockArgumentCaptor.capture());
      verify(prpProductStreamingService, times(1)).sendEvent(any(), responseDtoStrCaptor.capture(), any(), topicCaptor.capture(), any());

      // verify message in pubsub_outbox
      assertEquals(RESPONSE_TOPIC, topicCaptor.getValue());

      DkkfmResponseDto responseDto = objectMapper.readValue(responseDtoStrCaptor.getValue(), DkkfmResponseDto.class);

      //Проверяем productDto
      assertEquals(1, responseDto.getProducts().size());

      // Первый экземпляр валидный
      ProductDto validProduct = responseDto.getProducts().get(0);
      assertEquals(ResponseResultType.SUCCESS, validProduct.getBlockResult());
    }

    @Test
    @DisplayName("Создание новой блокировки в закрытом статусе, если не нашли в БД блокировку с changeDate <= requestDate")
    public void whenUnblockingActionAndDoesNotExistBlockWithChangeDateLessOrEqualsThanRequestDate_thenCreateNewClosedBlock() throws Exception {
      // Prepare
      UUID productId = UUID.randomUUID();
      Instant now = timeService.getCurrentInstant();
      Instant requestDate = now.plusSeconds(60 * 60 * 3);

      ProductDto validProductDto = getProductDto(productId);

      BlockType blockType = BlockType.HARDDT;
      RequestDetailsDto requestDetailsDto = getRequestDetailsDto(RequestType.UNBLOCK, blockType, requestDate);
      DkkfmRequestDto requestDto = getDkkfmRequestDto(List.of(validProductDto), requestDetailsDto);
      ProductInstanceEntity productInstance = getProductInstance(productId, InstanceStatus.ACTIVATED);

      ProductInstanceFlagsEntity mockedFlag = new ProductInstanceFlagsEntity();
      mockedFlag.setHasLock(0);

      when(blockFlagsRepository.getByProductInstanceId(any())).thenReturn(mockedFlag);
      when(productInstanceRepository.findById(productId)).thenReturn(Optional.of(productInstance));
      when(blockRepository.findMostRecentBlockByBlockGuid(validProductDto.getBlockId())).thenReturn(null);
      when(operationRepository.findLatestOperationWithStatus(any(), any())).thenReturn(timeService.toInstant(LocalDate.of(2023, 1, 1)));

      serviceFacade.processRequest(requestDto);

      verify(blockRepository, times(1)).save(blockArgumentCaptor.capture());
      verify(prpProductStreamingService, times(1)).sendEvent(any(), responseDtoStrCaptor.capture(), any(), topicCaptor.capture(), any());
      verify(blockFlagsRepository, times(0)).save(productInstancesFlagCaptor.capture());

      // Verify
      List<ProductInstanceBlocksEntity> allValues = blockArgumentCaptor.getAllValues();
      ProductInstanceBlocksEntity newBlock = allValues.get(0);

      assertEquals(productInstance.getId(), newBlock.getProductInstanceId());
      assertEquals(blockType.name(), newBlock.getBlockType());
      assertEquals(CLOSED.getName(), newBlock.getStatus());
      assertEquals(now, newBlock.getStartDate());
      assertEquals(now, newBlock.getEndDate());
      assertEquals(FMBS, newBlock.getSystem());
      assertEquals(false, newBlock.getLwf());
      assertEquals(requestDate, newBlock.getChangeDate());

      // verify message in pubsub_outbox
      assertEquals(RESPONSE_TOPIC, topicCaptor.getValue());

      DkkfmResponseDto responseDto = objectMapper.readValue(responseDtoStrCaptor.getValue(), DkkfmResponseDto.class);

      // Проверяем productDto
      assertEquals(1, responseDto.getProducts().size());
      // Первый экземпляр валидный
      ProductDto validProduct = responseDto.getProducts().get(0);
      assertEquals(ResponseResultType.SUCCESS, validProduct.getBlockResult());
    }

    @DisplayName("Закрытие существующей блокировки для ЭП в статусе CLOSED/DEACTIVATED с проставлением changeDate, когда в БД есть " +
        "активная блокировка с changeDate <= requestDate. Стримминг не вызываем")
    @ParameterizedTest
    @EnumSource(value = InstanceStatus.class, names = {"CLOSED", "DEACTIVATED"})
    public void whenUnblockingClosedProdInstAndExistsBlockWithChangeDateLessOrEqualsThanRequestDateAndItIsActive_thenCloseBlockWithoutStreaming(InstanceStatus status) throws Exception {
      // Prepare
      UUID productId = UUID.randomUUID();
      Instant now = timeService.getCurrentInstant();
      Instant requestDate = now.plusSeconds(60 * 60 * 3);

      ProductDto validProductDto = getProductDto(productId);

      BlockType blockType = BlockType.HARDDT;
      RequestDetailsDto requestDetailsDto = getRequestDetailsDto(RequestType.UNBLOCK, blockType, requestDate);
      DkkfmRequestDto requestDto = getDkkfmRequestDto(List.of(validProductDto), requestDetailsDto);
      ProductInstanceEntity productInstance = getProductInstance(productId, status);

      ProductInstanceBlocksEntity block = getProductInstanceBlock(
          productInstance,
          blockType,
          requestDate.minusSeconds(60 * 60 * 2),
          BlockingStatus.ACTIVATED);

      ProductInstanceFlagsEntity mockedFlag = new ProductInstanceFlagsEntity();
      mockedFlag.setHasLock(1);

      when(blockFlagsRepository.getByProductInstanceId(any())).thenReturn(mockedFlag);
      when(productInstanceRepository.findById(productId)).thenReturn(Optional.of(productInstance));
      when(blockRepository.findMostRecentBlockByBlockGuid(validProductDto.getBlockId())).thenReturn(block);
      when(operationRepository.findLatestOperationWithStatus(any(), any())).thenReturn(timeService.toInstant(LocalDate.of(2023, 1, 1)));

      serviceFacade.processRequest(requestDto);

      verify(blockRepository, times(1)).save(blockArgumentCaptor.capture());
      verify(prpProductStreamingService, times(1)).sendEvent(any(), responseDtoStrCaptor.capture(), any(), topicCaptor.capture(), any());
      verify(blockFlagsRepository, times(1)).save(productInstancesFlagCaptor.capture());

      // Verify
      List<ProductInstanceBlocksEntity> allValues = blockArgumentCaptor.getAllValues();
      ProductInstanceBlocksEntity existingBlock = allValues.get(0);

      assertEquals(CLOSED.getName(), existingBlock.getStatus());
      assertEquals(now, existingBlock.getEndDate());
      assertEquals(requestDate, existingBlock.getChangeDate());

      // Verify flag in productInstancesFlag
      ProductInstanceFlagsEntity flag = productInstancesFlagCaptor.getValue();
      assertThat(flag.getHasLock()).isEqualTo(0);

      // verify message in pubsub_outbox
      assertEquals(RESPONSE_TOPIC, topicCaptor.getValue());

      DkkfmResponseDto responseDto = objectMapper.readValue(responseDtoStrCaptor.getValue(), DkkfmResponseDto.class);

      // Проверяем productDto
      assertEquals(1, responseDto.getProducts().size());

      // Первый экземпляр валидный
      ProductDto validProduct = responseDto.getProducts().get(0);
      assertEquals(ResponseResultType.SUCCESS, validProduct.getBlockResult());

      //Validate accounts
      assertEquals(1, responseDto.getAccounts().size());

      //Validate cards
      assertEquals(1, responseDto.getCards().size());
    }
  }

  @Nested
  @DisplayName("Kafka listener level tests")
  class KafkListenerLevelTests {
    @Test
    @DisplayName("При получении запроса с ошибками ФЛК прямых полей DkkfmRequestDto выкидываем исключение")
    public void whenRequestHasMissingDirectFields_thenThrowError() throws Exception {
      DkkfmRequestDto requestDto = new DkkfmRequestDto();

      String requestStr = objectMapper.writeValueAsString(requestDto);
      ConsumerRecord<String, String> kafkaRec = new ConsumerRecord<>("", 0, 0, "", requestStr);

      DkkfmDtoValidationException ex = assertThrows(DkkfmDtoValidationException.class, () -> kafkaListener.listenRequestTopic(kafkaRec));

      assertThat(ex.getMessage()).contains("request: не должно равняться null", "products: не должно быть пустым");
    }

    @Test
    @DisplayName("При получении запроса с ошибками ФЛК в ProductDto отдаем ошибку в топик ответа")
    public void whenProductDtoFieldsAreIncorrect_thenSendErrorsBack() throws Exception {
      ProductDto missingBlockIdProductDto = getProductDto(UUID.randomUUID());
      missingBlockIdProductDto.setBlockId(null);

      ProductDto missingProductIdProductDto = getProductDto(UUID.randomUUID());
      missingProductIdProductDto.setProductId(null);

      RequestDetailsDto requestDetailsDto = getRequestDetailsDto(RequestType.UNBLOCK, BlockType.HARDDT, timeService.getCurrentInstant());
      DkkfmRequestDto requestDto = getDkkfmRequestDto(List.of(missingBlockIdProductDto, missingProductIdProductDto), requestDetailsDto);

      String requestStr = objectMapper.writeValueAsString(requestDto);
      ConsumerRecord<String, String> kafkaRec = new ConsumerRecord<>("", 0, 0, "", requestStr);

      kafkaListener.listenRequestTopic(kafkaRec);

      verify(blockRepository, times(0)).save(blockArgumentCaptor.capture());
      verify(prpProductStreamingService, times(1)).sendEvent(any(), responseDtoStrCaptor.capture(), any(), topicCaptor.capture(), any());
      verify(prpStreamService, times(0)).prpStreaming(any(), any(), any());

      // verify message in pubsub_outbox
      assertThat(topicCaptor.getValue()).isEqualTo(RESPONSE_TOPIC);

      DkkfmResponseDto responseDto = objectMapper.readValue(responseDtoStrCaptor.getValue(), DkkfmResponseDto.class);

      assertThat(responseDto.getProducts()).hasSize(2);

      // Validate first products
      ProductDto firstProduct = responseDto.getProducts().get(0);
      assertThat(firstProduct.getBlockResult()).isEqualTo(ResponseResultType.ERROR);
      assertThat(firstProduct.getErrorDescription()).isEqualTo("blockId: не должно быть пустым");
      assertThat(firstProduct.getBlockDate()).isEqualTo(timeService.getCurrentInstant());

      // Validate second products
      ProductDto secondProduct = responseDto.getProducts().get(1);
      assertThat(secondProduct.getBlockResult()).isEqualTo(ResponseResultType.ERROR);
      assertThat(secondProduct.getErrorDescription()).isEqualTo("productId: не должно равняться null");
      assertThat(secondProduct.getBlockDate()).isEqualTo(timeService.getCurrentInstant());
    }
  }

  private void validateNegativeAccountResponse(AccountDto accountDto) {
    assertThat(accountDto.getBlockResult()).isEqualTo(ResponseResultType.ERROR);
    assertThat(accountDto.getErrorDescription()).isEqualTo(E918.message());
  }

  private void validateNegativeCardsResponse(CardDto cardDto) {
    assertThat(cardDto.getBlockResult()).isEqualTo(ResponseResultType.ERROR);
    assertThat(cardDto.getErrorDescription()).isEqualTo(E918.message());
  }

  @BeforeEach
  void setup() {
    // Задаем локаль жестко, чтобы в сонаре не падало из-за английской локали
    Locale.setDefault(new Locale("ru", "RU"));
    // Инжектим в моки бины, чтобы можно было дергать реальные методы
    ReflectionTestUtils.setField(blockingService, "jooqProductInstanceFlagsRepository", blockFlagsRepository);
    when(blockingService.getProdInstFlagWithDecrHasLock(any(), eq(Boolean.TRUE))).thenCallRealMethod();
    when(blockingService.getProdInstFlagWithIncrHasLock(any(), eq(Boolean.TRUE))).thenCallRealMethod();
    when(blockingService.getProdInstFlagWithDecrHasBlock(any(), eq(Boolean.TRUE))).thenCallRealMethod();
    when(blockingService.getProdInstFlagWithIncrHasBlock(any(), eq(Boolean.TRUE))).thenCallRealMethod();
    when(blockingService.getFlagByProductInstanceId(any())).thenCallRealMethod();

    ReflectionTestUtils.setField(singleMessageAuditService, "auditEnabled", false);
    when(singleMessageAuditService.executeAuditProcess(any(), any(), any())).thenCallRealMethod();
    when(singleMessageAuditService.executeAuditProcess(any(), any(), any(), any())).thenCallRealMethod();
  }

  @Configuration
  @Import(TimeTestConfiguration.class)
  static class Config {
    @Bean
    ObjectMapper objectMapper() {
      return new ObjectMapper().findAndRegisterModules().registerModule(new JavaTimeModule());
    }

    @Bean
    ObjectUtils objectUtils(ObjectMapper objectMapper) {
      return new ObjectUtils(objectMapper);
    }

    @Bean
    TimeService timeService(Clock clock) {
      return new TimeService(clock);
    }

    @Bean
    DkkfmBlockingService dkkfmBlockingService(
        ObjectUtils objectUtils,
        JooqProductInstanceRepository productInstanceRepository,
        JooqProductInstanceBlockRepository blockRepository,
        JooqOperationsRepository operationRepository,
        JooqRegistersValueRepository balanceDao,
        TimeService timeService,
        JooqRegistersRepository registerRepository,
        BlockingService blockingService,
        JooqProductInstanceBlockFlagsRepository productInstancesFlagRepository,
        ValidationService validationService,
        DkkfmProperties properties,
        PrpProductStreamingService prpProductStreamingService,
        ObjectMapper objectMapper) {
      return new DkkfmBlockingService(
          objectUtils,
          productInstanceRepository,
          blockRepository,
          operationRepository,
          balanceDao,
          timeService,
          registerRepository,
          blockingService,
          productInstancesFlagRepository,
          validationService,
          properties,
          prpProductStreamingService,
          objectMapper);
    }

    @Bean
    DkkfmProperties dkkfmProperties() {
      DkkfmProperties properties = new DkkfmProperties();
      properties.setResponseTopic(RESPONSE_TOPIC);
      return properties;
    }

    @Bean
    DkkfmBlockingServiceFacade dkkfmBlockingServiceFacade(
        DkkfmBlockingService blockingService,
        PrpStreamService streamingPrpMapper,
        TimeService timeService) {
      return new DkkfmBlockingServiceFacade(blockingService, streamingPrpMapper, timeService);
    }

    @Bean
    Validator defaultValidator() {
      return new LocalValidatorFactoryBean();
    }

    @Bean
    PrpStreamService prpStreamService() {
      return new PrpStreamService();
    }

    @Bean
    ValidationService validationService(Validator validator) {
      return new ValidationService(validator);
    }

    @Bean
    DkkfmKafkaListener dkkfmKafkaListener(
        DkkfmBlockingServiceFacade serviceFacade,
        ObjectMapper objectMapper,
        ValidationService validationService,
        SingleMessageAuditService auditService
    ) {
      return new DkkfmKafkaListener(serviceFacade, objectMapper, validationService, auditService);
    }

  }

  private static class ResultCaptor<T> implements Answer {
    private T result = null;

    public T getResult() {
      return result;
    }

    @Override
    public T answer(InvocationOnMock invocationOnMock) throws Throwable {
      result = (T) invocationOnMock.callRealMethod();
      return result;
    }
  }
}
