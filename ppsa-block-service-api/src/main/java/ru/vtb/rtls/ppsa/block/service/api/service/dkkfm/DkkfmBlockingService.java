package ru.vtb.rtls.ppsa.block.service.api.service.dkkfm;

import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.vtb.ppsa.block.model.dto.base.BalanceType;
import ru.vtb.ppsa.block.model.dto.base.BlockingStatus;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.AccountDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.CardDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.DkkfmData;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.DkkfmRequestDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.DkkfmResponseDataDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.DkkfmResponseDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.EventStreamingDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.ProductDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.RequestDetailsDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.ResponseDetailsDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.enums.RequestType;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.enums.ResponseResultType;
import ru.vtb.rtls.ppsa.block.service.api.outbox.service.OutboxService;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqOperationsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockFlagsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqRegisterValueRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqRegistersRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.projection.BalanceProjection;
import ru.vtb.rtls.ppsa.block.service.api.service.BlockingService;
import ru.vtb.rtls.ppsa.block.service.api.service.validator.ValidationService;
import ru.vtb.rtls.ppsa.block.service.api.utils.ObjectUtils;
import ru.vtb.rtls.ppsa.dbmodel.EtagService;
import ru.vtb.rtls.ppsa.dbmodel.enums.BlockType;
import ru.vtb.rtls.ppsa.dbmodel.enums.InstanceStatus;
import ru.vtb.rtls.ppsa.dbmodel.enums.OperationStatus;
import ru.vtb.rtls.ppsa.dictionary.model.generated.jooq.tables.pojos.Dict097Tbl1Entity;
import ru.vtb.rtls.ppsa.dictionary.model.repository.dict.Dict097Tbl1Repository;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.OperationsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceBlocksEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceFlagsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegistersEntity;
import ru.vtb.rtls.ppsa.observability.metrics.infrastructure.util.BusinessErrorContext;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;

import static java.util.Objects.isNull;
import static org.apache.commons.lang3.ObjectUtils.defaultIfNull;
import static ru.vtb.ppsa.block.model.dto.base.BlockingStatus.CLOSED;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E1600;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E1629;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E800;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E917;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E918;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E919;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E920;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constants.Systems.FMBS;
import static ru.vtb.rtls.ppsa.dbmodel.enums.BlockType.BLOCK_SUM_DT;
import static ru.vtb.rtls.ppsa.dbmodel.enums.BlockType.KYCDT;
import static ru.vtb.rtls.ppsa.dbmodel.enums.BlockType.KYCDTCT;
import static ru.vtb.rtls.ppsa.generated.jooq.Tables.PRODUCT_INSTANCE;
import static ru.vtb.rtls.ppsa.generated.jooq.Tables.REGISTERS;

@Log4j2
@Service
@RequiredArgsConstructor
public class DkkfmBlockingService {
  private static final Set<InstanceStatus> STATUSES_TO_PREVENT_STREAMING = Set.of(InstanceStatus.CLOSED, InstanceStatus.DEACTIVATED);
  private static final List<BlockType> EXCLUDE_TYPES = List.of(KYCDT, KYCDTCT);

  private static final String NOT_UNIQUE_PRODUCT_NUMBER_ERROR = "В списке продуктов есть экземпляры с одинаковыми productNumber";
  private static final String MESSAGE_ID_HEADER = "uip-message-id";
  private static final String OWNER_DKKFM = "FMBS";

  private final ObjectUtils objectUtils;
  private final EtagService etagService;
  private final JooqProductInstanceRepository productInstanceRepository;
  private final JooqProductInstanceBlockRepository blockRepository;
  private final JooqOperationsRepository operationRepository;
  private final JooqRegisterValueRepository balanceDao;
  private final TimeService timeService;
  private final JooqRegistersRepository registerRepository;
  private final BlockingService blockingService;
  private final JooqProductInstanceBlockFlagsRepository productInstancesFlagRepository;
  private final ValidationService validationService;
  private final OutboxService outboxService;
  private final BusinessErrorContext businessErrorContext;
  private final Dict097Tbl1Repository dict097Tbl1Repository;

  @SneakyThrows
  @Transactional
  public DkkfmResponseDataDto handleBlockChange(DkkfmRequestDto requestDto) {
    RequestDetailsDto requestDetails = requestDto.getRequest();
    RequestType requestType = requestDetails.getRequestType();
    DkkfmResponseDataDto dkkfmResponseDataDto = new DkkfmResponseDataDto();

    validateRequest(requestDto);

    DkkfmResponseDto responseDto = new DkkfmResponseDto();
    responseDto.setResponse(createResponseDetailsDto(requestDetails));

    List<ProductDto> products = requestDto.getProducts();
    if (products != null) {
      // В зависимости от типа запроса используем разный метод обработки продукта
      BiFunction<ProductDto, RequestDetailsDto, DkkfmData> handlerFn = requestType == RequestType.BLOCK
          ? this::processBlockOnProduct
          : this::processUnblockOnProduct;

      List<DkkfmData> dkkfmDataList = products.stream()
          .map(p -> handlerFn.apply(p, requestDetails))
          .toList();

      products = dkkfmDataList
          .stream()
          .map(DkkfmData::getProductDto)
          .toList();
      responseDto.setProducts(products);

      List<EventStreamingDto> eventStreamingDtoList = dkkfmDataList.stream()
          .map(DkkfmData::getEventStreamingDtoList)
          .filter(Objects::nonNull)
          .toList();
      dkkfmResponseDataDto.setEventStreamingDtoList(eventStreamingDtoList);
    }

    List<AccountDto> accounts = requestDto.getAccounts();
    if (accounts != null) {
      responseDto.setAccounts(accounts.stream().map(this::processBlockOnAccount).toList());
    }

    List<CardDto> cards = requestDto.getCards();
    if (cards != null) {
      responseDto.setCards(cards.stream().map(this::processBlockOnCard).toList());
    }
    dkkfmResponseDataDto.setDkkfmResponseDto(responseDto);
    outboxService.sendMessage(
        dkkfmResponseDataDto.getDkkfmResponseDto().getResponse().getRequestId(),
        dkkfmResponseDataDto.getDkkfmResponseDto(),
        Map.of(MESSAGE_ID_HEADER, UUID.randomUUID().toString())
    );
    return dkkfmResponseDataDto;
  }

  private ProductProcessingResult fetchProductWithInstance(ProductDto productDto, RequestDetailsDto requestDetails) {
    DkkfmData dkkfmData = new DkkfmData();
    ProductDto result = objectUtils.clone(productDto);

    // Если есть ошибки, то нечего дальше обрабатывать
    if (result.getBlockResult() == ResponseResultType.ERROR) {
      dkkfmData.setProductDto(result);
      return new ProductProcessingResult(null, dkkfmData, null);
    }

    UUID productId = result.getProductId();

    // 1. читаем ЭП
    ProductInstanceEntity productInstance = productInstanceRepository.findById(productId).orElse(null);
    if (productInstance == null) {
      setError(requestDetails, result, E1600.getDesc());
      businessErrorContext.mark(E1600.getCode());
      dkkfmData.setProductDto(result);
      return new ProductProcessingResult(null, dkkfmData, null);
    }
    return new ProductProcessingResult(result, dkkfmData, productInstance);
  }

  private record ProductProcessingResult(ProductDto result, DkkfmData dkkfmData,
                                         ProductInstanceEntity productInstance) {
  }

  private DkkfmData processUnblockOnProduct(ProductDto productDto, RequestDetailsDto requestDetails) {
    ProductProcessingResult processingResult = fetchProductWithInstance(productDto, requestDetails);
    if (isNull(processingResult.result) && isNull(processingResult.productInstance)) {
      return processingResult.dkkfmData;
    }

    // 3. Ищем блокировку по blockId
    String blockId = productDto.getBlockId();
    ProductInstanceBlocksEntity block = blockRepository.findMostRecentBlockByBlockGuid(blockId);

    Instant requestDate = requestDetails.getRequestDate();

    boolean needToDecreaseLock = true;
    // 4.1 Если не нашли блокировку, то создаем в закрытом статусе
    if (block == null) {
      createBlock(requestDetails, processingResult.productInstance, blockId, false);
      needToDecreaseLock = false;
    } else {
      // 4.2 Если нашли, то сравниваем changeDate с requestDate
      // 4.2.1 Если changeDate > requestDate, то ничего не делаем
      // 4.2.2 Если changeDate <= requestDate, то меняем статус на Закрытый и меняем значение changeDate на requestDate
      // 4.2.2.1 Если статус блокировки CLOSED, то не уменьшаем счетчик hasLock
      if (block.getChangeDate().compareTo(requestDate) <= 0) {
        needToDecreaseLock = !CLOSED.getName().equals(block.getStatus());
        block.setStatus(CLOSED.getName());
        block.setChangeDate(requestDate);
        block.setEndDate(timeService.getCurrentInstant());
        blockRepository.update(block);
      } else {
        setError(requestDetails, processingResult.result, E920.getDesc());
        businessErrorContext.mark(E920.getCode());
        processingResult.dkkfmData.setProductDto(processingResult.result);
        return processingResult.dkkfmData;
      }
    }

    if (needToDecreaseLock) {
      // Декримент и сохранение флага HasLock
      processingResult.dkkfmData
          .setEventStreamingDtoList(decrementFlagAndStreamData(processingResult.productInstance, blockId, requestDetails));
    }

    // заполняем доп данные
    setProductDtoResponseData(processingResult.result, processingResult.productInstance, requestDetails);
    processingResult.result.setBlockResult(ResponseResultType.SUCCESS);
    processingResult.dkkfmData.setProductDto(processingResult.result);
    return processingResult.dkkfmData;
  }

  private EventStreamingDto incrementFlagAndStreamData(
      ProductInstanceEntity productInstance,
      String blockId,
      RequestDetailsDto requestDetails) {
    ru.vtb.rtls.ppsa.dbmodel.enums.BlockType blockType = requestDetails.getTypeBlockLine();
    ProductInstanceFlagsEntity prodInstFlag;
    if (BLOCK_SUM_DT == blockType) {
      prodInstFlag = blockingService.getProdInstFlagWithIncrHasBlock(productInstance.getId(), true);
    } else {
      prodInstFlag = blockingService.getProdInstFlagWithIncrHasLock(productInstance.getId(), true);
    }

    productInstancesFlagRepository.update(prodInstFlag);

    return postProcessingAndStreaming(productInstance, blockId, requestDetails.getRequestType());
  }

  private EventStreamingDto decrementFlagAndStreamData(
      ProductInstanceEntity productInstance,
      String blockId,
      RequestDetailsDto requestDetails) {
    BlockType blockType = requestDetails.getTypeBlockLine();
    ProductInstanceFlagsEntity prodInstFlag;
    if (BLOCK_SUM_DT == blockType) {
      prodInstFlag = blockingService.getProdInstFlagWithDecrHasBlock(productInstance.getId(), true);
    } else {
      prodInstFlag = blockingService.getProdInstFlagWithDecrHasLock(productInstance.getId(), true);
    }

    productInstancesFlagRepository.update(prodInstFlag);

    return postProcessingAndStreaming(productInstance, blockId, requestDetails.getRequestType());
  }

  private EventStreamingDto postProcessingAndStreaming(ProductInstanceEntity productInstance, String blockId, RequestType requestType) {
    InstanceStatus status = productInstance.getStatus();
    if (requestType == RequestType.UNBLOCK && STATUSES_TO_PREVENT_STREAMING.contains(status)) {
      log.info("Пропускаем пост-процессинг и стримминг для закрытых продуктов. status={}", status);
      return null;
    }

    blockingService.blockPostProcessing(productInstance.getId(), blockId);
    etagService.updateWithEtag(productInstance.getId(), List.of(PRODUCT_INSTANCE, REGISTERS));

    return new EventStreamingDto(productInstance, blockId);
  }

  private DkkfmData processBlockOnProduct(ProductDto productDto, RequestDetailsDto requestDetails) {
    ProductProcessingResult processingResult = fetchProductWithInstance(productDto, requestDetails);
    if (isNull(processingResult.result) && isNull(processingResult.productInstance)) {
      return processingResult.dkkfmData;
    }

    // 2. Проверка не закрыт ли ЭП
    if (processingResult.productInstance.getStatus() == InstanceStatus.CLOSED) {
      setProductDtoResponseData(processingResult.result, processingResult.productInstance, requestDetails);
      setError(requestDetails, processingResult.result, E1629.getDesc());
      businessErrorContext.mark(E1629.getCode());
      processingResult.dkkfmData.setProductDto(processingResult.result);
      return processingResult.dkkfmData;
    }

    // 3. Ищем блокировку по blockId
    String blockId = productDto.getBlockId();
    ProductInstanceBlocksEntity block = blockRepository.findMostRecentBlockByBlockGuid(blockId);

    Instant requestDate = requestDetails.getRequestDate();

    // 4.1.1 Если блокировка не нашлась, то создаем новую.
    if (block == null) {
      List<ProductInstanceBlocksEntity> blocksFromProduct = blockRepository.findAllByProductId(processingResult.result.getProductId());
      if (!blocksFromProduct.isEmpty()) {
        boolean existsBlockType = blocksFromProduct.stream().anyMatch(b ->
            Objects.equals(b.getBlockType().name(), requestDetails.getTypeBlockLine().name())
            && Objects.equals(b.getStatus(), BlockingStatus.ACTIVATED.getName()));
        if (existsBlockType && requestDetails.getTypeBlockLine() != BLOCK_SUM_DT) {
          setProductDtoResponseData(processingResult.result, processingResult.productInstance, requestDetails);
          setError(requestDetails, processingResult.result, E917.getDesc());
          businessErrorContext.mark(E917.getCode());
          processingResult.dkkfmData.setProductDto(processingResult.result);
          return processingResult.dkkfmData;
        }
      }
      createBlock(requestDetails, processingResult.productInstance, blockId, true);
      processingResult.dkkfmData
          .setEventStreamingDtoList(incrementFlagAndStreamData(processingResult.productInstance, blockId, requestDetails));
    } else {
      // 4.1.2 Если блокировку нашли, то сравниваем ее changeDate с requestDate
      // 4.1.2.1 Если changeDate > requestDate, то ничего не делаем
      // 4.1.2.2 Если changeDate <= requestDate, то проверяем меняется ли тип:
      //  - Если меняется, то закрываем блокировку со сменой ChangeDate = requestDate, и создаем новую
      //  - Иначе меняем статус на рабочий и меняем значение реквизита changeDate на requestDate
      if (block.getChangeDate().compareTo(requestDate) <= 0) {
        block.setStatus(CLOSED.getName());
        block.setChangeDate(requestDate);
        block.setEndDate(timeService.getCurrentInstant());
        blockRepository.update(block);
        processingResult.dkkfmData
            .setEventStreamingDtoList(decrementFlagAndStreamData(processingResult.productInstance, blockId, requestDetails));

        createBlock(requestDetails, processingResult.productInstance, blockId, true);
        processingResult.dkkfmData
            .setEventStreamingDtoList(incrementFlagAndStreamData(processingResult.productInstance, blockId, requestDetails));
      } else {
        setError(requestDetails, processingResult.result, E920.getDesc());
        businessErrorContext.mark(E920.getCode());
        processingResult.dkkfmData.setProductDto(processingResult.result);
        return processingResult.dkkfmData;
      }
    }

    // заполняем доп данные
    setProductDtoResponseData(processingResult.result, processingResult.productInstance, requestDetails);
    processingResult.result.setBlockResult(ResponseResultType.SUCCESS);
    processingResult.dkkfmData.setProductDto(processingResult.result);
    return processingResult.dkkfmData;
  }

  private void createBlock(RequestDetailsDto requestDetails, ProductInstanceEntity productInstance, String blockId, boolean isActive) {
    String status = isActive
        ? BlockingStatus.ACTIVATED.getName()
        : CLOSED.getName();
    Instant now = timeService.getCurrentInstant();

    BlockType blockType = requestDetails.getTypeBlockLine();
    ProductInstanceBlocksEntity newBlock = new ProductInstanceBlocksEntity();
    newBlock.setProductInstanceId(productInstance.getId());
    newBlock.setBlockType(ru.vtb.rtls.ppsa.dbmodel.enums.BlockType.valueOf(blockType.name()));
    newBlock.setStatus(status);
    newBlock.setStartDate(now);
    newBlock.setFirstBlock(now);
    newBlock.setBlockGuid((blockId));
    newBlock.setSystem(FMBS);
    newBlock.setLwf(false);
    newBlock.setChangeDate(requestDetails.getRequestDate());

    if (!isActive) {
      newBlock.setEndDate(now);
    }

    if (BLOCK_SUM_DT == blockType) {
      newBlock.setBlockAmount(requestDetails.getBlockAmount());
    }

    blockRepository.save(newBlock);
  }

  private void validateRequest(DkkfmRequestDto requestDto) {
    List<ProductDto> products = requestDto.getProducts();
    String requestId = requestDto.getRequest().getRequestId();
    String mdmId = requestDto.getProducts().getFirst().getClientId() != null ? requestDto.getProducts().getFirst().getClientId() : "";
    log.info("## Валидация DKKFM, requestId={}, mdmId={}", requestId, mdmId);
    if (products == null || products.isEmpty()) {
      log.info("В запросе изменения блокировки ДККФМ (mdmId = {}) нет экземпляров продуктов. {}", mdmId, requestDto);
      return;
    }

    RequestDetailsDto requestDetails = requestDto.getRequest();
    RequestType requestType = requestDetails.getRequestType();

    // Проверяем тип блокировки
    if (requestType != RequestType.BLOCK && requestType != RequestType.UNBLOCK) {
      String error = "Тип запроса блокировки %s не поддерживается. mdmId = %s".formatted(requestType, mdmId);
      products.forEach(product -> setError(requestDetails, product, error));
      return;
    }

    if (BLOCK_SUM_DT == requestDetails.getTypeBlockLine() && requestDetails.getBlockAmount() == null) {
      String messValue = "%s , поле blockAmount = 0, mdmId = %s".formatted(E800.getDesc(), mdmId);
      products.forEach(product -> setError(requestDetails, product, messValue));
      return;
    }

    List<UUID> existingProductIds = new ArrayList<>(products.size());
    for (ProductDto product : products) {
      // Проверяем ФЛК продукта
      String errors = validationService.validateDto(product);
      if (errors != null) {
        setError(requestDetails, product, errors);
        continue;
      }

      // Проверяем есть ли дубликаты ЭП
      UUID productId = product.getProductId();
      if (existingProductIds.contains(productId)) {
        setError(requestDetails, product, NOT_UNIQUE_PRODUCT_NUMBER_ERROR);
        continue;
      }
      existingProductIds.add(productId);

      // Проверяем на поддерживаемый тип блокировки
      BlockType blockType = requestDetails.getTypeBlockLine();
      List<Dict097Tbl1Entity> values = dict097Tbl1Repository.findEntitiesByValues(Set.of(blockType.name()));
      boolean isNotDkkfmType = CollectionUtils.isEmpty(values)
                               || values.stream().noneMatch(value -> Objects.equals(value.getOwnerBlock(), OWNER_DKKFM));
      if (isNotDkkfmType || EXCLUDE_TYPES.contains(blockType)) {
        setError(requestDetails, product, E919.getDesc());
      }

    }
    log.info("## Валидация DKKFM окончена, requestId={}, mdmId={}", requestId, mdmId);
  }

  private ResponseDetailsDto createResponseDetailsDto(RequestDetailsDto requestDetails) {
    ResponseDetailsDto responseDetailsDto = new ResponseDetailsDto();
    responseDetailsDto.setResponseId(UUID.randomUUID());
    responseDetailsDto.setRequestId(requestDetails.getRequestId());
    responseDetailsDto.setClientId(requestDetails.getClientId());
    responseDetailsDto.setResponseDate(timeService.getCurrentInstant());
    return responseDetailsDto;
  }

  private void setProductDtoResponseData(ProductDto result, ProductInstanceEntity productInstance, RequestDetailsDto requestDetails) {
    UUID prodInstId = productInstance.getId();
    setCurrencyAmountAndTransactionLastDate(result, productInstance, requestDetails);

    RegistersEntity prodInstRegister = registerRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(prodInstId, true);
    if (prodInstRegister != null) {
      result.setAccountId(String.valueOf(prodInstRegister.getAccGlobalId()));
      result.setAccountNumber(prodInstRegister.getAccNumber());
    } else {
      log.warn("Не найден основной регистр для productInstance с id {}", prodInstId);
      result.setAccountId(null);
      result.setAccountNumber(null);
    }

    result.setBlockDate(timeService.getCurrentInstant());
  }

  private void setCurrencyAmountAndTransactionLastDate(
      ProductDto result,
      ProductInstanceEntity productInstance,
      RequestDetailsDto requestDetails
  ) {
    UUID prodInstId = productInstance.getId();
    BigDecimal accountingBalance = null;
    BalanceProjection registerBalance = balanceDao.findLatestMainRegisterBalanceByType(prodInstId, BalanceType.CURRENT.name())
        .orElse(null);
    if (registerBalance != null) {
      accountingBalance = registerBalance.value();
    }
    BigDecimal amount = accountingBalance;
    if (BLOCK_SUM_DT == requestDetails.getTypeBlockLine()) {
      BigDecimal authDebit = null;
      ProductInstanceFlagsEntity flag = blockingService.getFlagByProductInstanceId(prodInstId);
      if (flag != null) {
        authDebit = flag.getHasHold();
      }
      authDebit = defaultIfNull(authDebit, BigDecimal.ZERO);
      accountingBalance = defaultIfNull(accountingBalance, BigDecimal.ZERO);

      BigDecimal blockAmount = requestDetails.getBlockAmount();

      amount = blockAmount.min(accountingBalance.subtract(authDebit));
      amount = amount.max(BigDecimal.ZERO);
    }
    if (amount != null) {
      result.setCurrencyAmount(amount);
    }
    Instant instant;
    OperationsEntity operation = null;
    if (registerBalance != null) {
      operation = operationRepository.findById(registerBalance.lastOperationId()).orElse(null);
    }
    if (operation == null || !Objects.equals(operation.getStatus(), OperationStatus.EXECUTED)) {
      instant = operationRepository.findLatestOperationWithStatus(prodInstId, OperationStatus.EXECUTED);
    } else {
      instant = timeService.toInstant(operation.getOperationDate());
    }
    result.setTransactionLastDate(instant);
  }

  private void setError(RequestDetailsDto requestDetails, ProductDto productDto, String error) {
    productDto.setBlockResult(ResponseResultType.ERROR);
    productDto.setErrorDescription(error);
    productDto.setBlockDate(timeService.getCurrentInstant());

    String mdmId = requestDetails.getClientId();
    log.info("{}\nДетали: mdmId = {}, productId = {}", error, mdmId, productDto.getProductId());
  }

  private AccountDto processBlockOnAccount(AccountDto accountDto) {
    AccountDto result = objectUtils.clone(accountDto);
    result.setBlockResult(ResponseResultType.ERROR);
    result.setErrorDescription(E918.getDesc());
    businessErrorContext.mark(E918.getCode());
    return result;
  }

  private CardDto processBlockOnCard(CardDto cardDto) {
    CardDto result = objectUtils.clone(cardDto);
    result.setBlockResult(ResponseResultType.ERROR);
    result.setErrorDescription(E918.getDesc());
    businessErrorContext.mark(E918.getCode());
    return result;
  }
}
