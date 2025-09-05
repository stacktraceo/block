package ru.vtb.rtls.ppsa.block.service.api.service.dkkfm;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.vtb.ppsa.block.model.dto.base.BalanceType;
import ru.vtb.ppsa.block.model.dto.base.BlockingStatus;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;
import ru.vtb.rtls.ppsa.block.service.api.configuration.properties.DkkfmProperties;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.AccountDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.CardDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.DkkfmData;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.DkkfmRequestDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.DkkfmResponseDataDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.DkkfmResponseDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.ProductDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.PrpStreamingDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.RequestDetailsDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.ResponseDetailsDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.enums.BlockType;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.enums.RequestType;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.enums.ResponseResultType;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqOperationsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockFlagsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqRegistersRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqRegistersValueRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.projection.BalanceProjection;
import ru.vtb.rtls.ppsa.block.service.api.service.BlockingService;
import ru.vtb.rtls.ppsa.block.service.api.service.validator.ValidationService;
import ru.vtb.rtls.ppsa.block.service.api.streaming.PrpProductStreamingService;
import ru.vtb.rtls.ppsa.block.service.api.utils.ObjectUtils;
import ru.vtb.rtls.ppsa.dbmodel.enums.InstanceStatus;
import ru.vtb.rtls.ppsa.dbmodel.enums.OperationStatus;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceBlocksEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceFlagsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegistersEntity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;

import static org.apache.commons.lang3.ObjectUtils.defaultIfNull;
import static ru.vtb.ppsa.block.model.dto.base.BlockingStatus.CLOSED;
import static ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.enums.BlockType.BLOCK_SUM_DT;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E1600;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E1601;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E905;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E918;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E919;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constants.Systems.FMBS;

@Log4j2
@Service
@RequiredArgsConstructor
public class DkkfmBlockingService {
  private static final Set<InstanceStatus> STATUSES_TO_PREVENT_STREAMING = Set.of(InstanceStatus.CLOSED, InstanceStatus.DEACTIVATED);

  private static final String NOT_UNIQUE_PRODUCT_NUMBER_ERROR = "В списке продуктов есть экземпляры с одинаковыми productNumber";
  private static final String UASP_STREAMING_ERROR = "Ошибка при создании события изменения статуса блокировки '{}' с типом = {}, mdmId={}";
  private static final String DKKFM = "DKKFM";
  private static final String MESSAGE_ID_HEADER = "uip-message-id";

  private final ObjectUtils objectUtils;
  private final JooqProductInstanceRepository productInstanceRepository;
  private final JooqProductInstanceBlockRepository blockRepository;
  private final JooqOperationsRepository operationRepository;
  private final JooqRegistersValueRepository balanceDao;
  private final TimeService timeService;
  private final JooqRegistersRepository registerRepository;
  private final BlockingService blockingService;
  private final JooqProductInstanceBlockFlagsRepository productInstancesFlagRepository;
  private final ValidationService validationService;
  private final DkkfmProperties properties;
  private final PrpProductStreamingService prpProductStreamingService;
  private final ObjectMapper objectMapper;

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

      List<PrpStreamingDto> prpStreamingDtoList = dkkfmDataList.stream()
          .map(DkkfmData::getPrpStreamingDtoList)
          .filter(Objects::nonNull)
          .toList();
      dkkfmResponseDataDto.setPrpStreamingDtoList(prpStreamingDtoList);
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
    prpProductStreamingService.sendEvent(
        requestDto.getRequest().getRequestId(),
        objectMapper.writeValueAsString(dkkfmResponseDataDto.getDkkfmResponseDto()),
        DKKFM,
        properties.getResponseTopic(),
        Map.of(MESSAGE_ID_HEADER, UUID.randomUUID().toString())
    );
    return dkkfmResponseDataDto;
  }

  private DkkfmData processUnblockOnProduct(ProductDto productDto, RequestDetailsDto requestDetails) {
    ProductDto result = objectUtils.clone(productDto);
    DkkfmData dkkfmData = new DkkfmData();

    // Если есть ошибки, то нечего дальше обрабатывать
    if (result.getBlockResult() == ResponseResultType.ERROR) {
      dkkfmData.setProductDto(result);
      return dkkfmData;
    }

    UUID productId = result.getProductId();

    // 1. читаем ЭП
    ProductInstanceEntity productInstance = productInstanceRepository.findById(productId).orElse(null);
    if (productInstance == null) {
      setError(requestDetails, result, E1600.message());
      dkkfmData.setProductDto(result);
      return dkkfmData;
    }

    // 3. Ищем блокировку по blockId
    String blockId = productDto.getBlockId();
    ProductInstanceBlocksEntity block = blockRepository.findMostRecentBlockByBlockGuid(blockId);

    Instant requestDate = requestDetails.getRequestDate();

    boolean needToDecreaseLock = true;
    // 4.1 Если не нашли блокировку, то создаем в закрытом статусе
    if (block == null) {
      createBlock(requestDetails, productInstance, blockId, false);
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
        blockRepository.save(block);
      }
    }

    if (needToDecreaseLock) {
      // Декримент и сохранение флага HasLock
      dkkfmData.setPrpStreamingDtoList(decrementFlagAndStreamData(productInstance, blockId, requestDetails));
    }

    // заполняем доп данные
    setProductDtoResponseData(result, productInstance, requestDetails);
    result.setBlockResult(ResponseResultType.SUCCESS);
    dkkfmData.setProductDto(result);
    return dkkfmData;
  }

  private PrpStreamingDto incrementFlagAndStreamData(
          ProductInstanceEntity productInstance,
          String blockId,
          RequestDetailsDto requestDetails) {
    BlockType blockType = requestDetails.getTypeBlockLine();
    ProductInstanceFlagsEntity prodInstFlag;
    if (BLOCK_SUM_DT == blockType) {
      prodInstFlag = blockingService.getProdInstFlagWithIncrHasBlock(productInstance.getId(), true);
    } else {
      prodInstFlag = blockingService.getProdInstFlagWithIncrHasLock(productInstance.getId(), true);
    }
    if (prodInstFlag != null) {
      productInstancesFlagRepository.save(prodInstFlag);
    }
    return postProcessingAndStreaming(productInstance, blockId, requestDetails.getRequestType());
  }

  private PrpStreamingDto decrementFlagAndStreamData(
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
    if (prodInstFlag != null) {
      productInstancesFlagRepository.save(prodInstFlag);
    }
    return postProcessingAndStreaming(productInstance, blockId, requestDetails.getRequestType());
  }

  private PrpStreamingDto postProcessingAndStreaming(ProductInstanceEntity productInstance, String blockId, RequestType requestType) {
    InstanceStatus status = productInstance.getStatus();
    if (requestType == RequestType.UNBLOCK && STATUSES_TO_PREVENT_STREAMING.contains(status)) {
      log.info("Пропускаем пост-процессинг и стримминг для закрытых продуктов. status={}", status);
      return null;
    }
//    TODO Постпроцессинг
//    TODO создание или обновление etag
    return new PrpStreamingDto(productInstance);
  }

  private DkkfmData processBlockOnProduct(ProductDto productDto, RequestDetailsDto requestDetails) {
    ProductDto result = objectUtils.clone(productDto);
    DkkfmData dkkfmData = new DkkfmData();

    // Если есть ошибки, то нечего дальше обрабатывать
    if (result.getBlockResult() == ResponseResultType.ERROR) {
      dkkfmData.setProductDto(result);
      return dkkfmData;
    }
    // Проверка blockAmount
    if (!isBlockAmountValid(requestDetails)) {
      setError(requestDetails, result, E905.message());
      dkkfmData.setProductDto(result);
      return dkkfmData;
    }

    UUID productId = result.getProductId();

    // 1. читаем ЭП
    ProductInstanceEntity productInstance = productInstanceRepository.findById(productId).orElse(null);
    if (productInstance == null) {
      setError(requestDetails, result, E1600.message());
      dkkfmData.setProductDto(result);
      return dkkfmData;
    }

    // 2. Проверка не закрыт ли ЭП
    if (productInstance.getStatus() == InstanceStatus.CLOSED) {
      setProductDtoResponseData(result, productInstance, requestDetails);
      setError(requestDetails, result, E1601.message());
      dkkfmData.setProductDto(result);
      return dkkfmData;
    }

    // 3. Ищем блокировку по blockId
    String blockId = productDto.getBlockId();
    ProductInstanceBlocksEntity block = blockRepository.findMostRecentBlockByBlockGuid(blockId);

    Instant requestDate = requestDetails.getRequestDate();

    // 4.1.1 Если блокировка не нашлась, то создаем новую.
    if (block == null) {
      createBlock(requestDetails, productInstance, blockId, true);
    } else {
      // 4.1.2 Если блокировку нашли, то сравниваем ее changeDate с requestDate
      // 4.1.2.1 Если changeDate > requestDate, то ничего не делаем
      // 4.1.2.2 Если changeDate <= requestDate, то проверяем меняется ли тип:
      //  - Если меняется, то закрываем блокировку со сменой ChangeDate = requestDate, и создаем новую
      //  - Иначе меняем статус на рабочий и меняем значение реквизита changeDate на requestDate
      if (block.getChangeDate().compareTo(requestDate) <= 0) {
        if (isCriticalDataChanged(block, requestDetails)) {
          block.setStatus(CLOSED.getName());
          block.setChangeDate(requestDate);
          block.setEndDate(timeService.getCurrentInstant());
          blockRepository.save(block);
          dkkfmData.setPrpStreamingDtoList(decrementFlagAndStreamData(productInstance, blockId, requestDetails));

          createBlock(requestDetails, productInstance, blockId, true);
        } else {
          block.setStatus(BlockingStatus.ACTIVATED.getName());
          block.setChangeDate(requestDate);
          blockRepository.save(block);
        }
      }
    }

    // Инкримент и сохранение флага HasLock
    dkkfmData.setPrpStreamingDtoList(incrementFlagAndStreamData(productInstance, blockId, requestDetails));

    // заполняем доп данные
    setProductDtoResponseData(result, productInstance, requestDetails);
    result.setBlockResult(ResponseResultType.SUCCESS);
    dkkfmData.setProductDto(result);
    return dkkfmData;
  }

  private boolean isBlockAmountValid(RequestDetailsDto requestDetails) {
    if (BLOCK_SUM_DT != requestDetails.getTypeBlockLine()) {
      return true;
    }
    BigDecimal blockAmount = requestDetails.getBlockAmount();
    return blockAmount != null && blockAmount.compareTo(BigDecimal.ZERO) > 0;
  }

  private boolean isCriticalDataChanged(ProductInstanceBlocksEntity block, RequestDetailsDto requestDetails) {
    String status = block.getStatus();
    boolean isBlockRequest = RequestType.BLOCK == requestDetails.getRequestType();
    if (isBlockRequest && CLOSED.getName().equals(status)) {
      return true;
    }

    BlockType requestedBlockType = requestDetails.getTypeBlockLine();
    String blockType = block.getBlockType();
    if (!requestedBlockType.name().equals(blockType)) {
      return true;
    }

    if (BLOCK_SUM_DT == requestedBlockType) {
      BigDecimal newBlockAmount = requestDetails.getBlockAmount();
      if (newBlockAmount.compareTo(block.getBlockAmount()) != 0) {
        return true;
      }
    }

    return false;
  }

  private void createBlock(RequestDetailsDto requestDetails, ProductInstanceEntity productInstance, String blockId, boolean isActive) {
    String status = isActive
        ? BlockingStatus.ACTIVATED.getName()
        : CLOSED.getName();
    Instant now = timeService.getCurrentInstant();

    BlockType blockType = requestDetails.getTypeBlockLine();
    ProductInstanceBlocksEntity newBlock = new ProductInstanceBlocksEntity();
    newBlock.setProductInstanceId(productInstance.getId());
    newBlock.setBlockType(blockType.name());
    newBlock.setStatus(status);
    newBlock.setStartDate(now);
    newBlock.setFirstBlock(now);
    newBlock.setBlockGuid(UUID.fromString(blockId));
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

    if (products == null || products.isEmpty()) {
      String mdmId = "";
      if (requestDto.getRequest() != null) {
        mdmId = requestDto.getRequest().getClientId();
      }
      log.error("В запросе изменения блокировки ДККФМ (mdmId = {}) нет экземпляров продуктов. {}", mdmId, requestDto);
      return;
    }

    RequestDetailsDto requestDetails = requestDto.getRequest();
    RequestType requestType = requestDetails.getRequestType();

    // Проверяем тип блокировки
    if (requestType != RequestType.BLOCK && requestType != RequestType.UNBLOCK) {
      String error = "Тип запроса блокировки " + requestType + " не поддерживается.";
      products.forEach(product -> {
        setError(requestDetails, product, error);
      });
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
      if (blockType == BlockType.KYCDT || blockType == BlockType.KYCDTCT) {
        setError(requestDetails, product, E919.message());
        continue;
      }

    }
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
    Instant instant = operationRepository.findLatestOperationWithStatus(prodInstId, OperationStatus.EXECUTED.name());

    if (instant != null) {
      result.setTransactionLastDate(instant);
    }

    BigDecimal amount = getCurrencyAmountForResponse(requestDetails, prodInstId);
    if (amount != null) {
      result.setCurrencyAmount(amount);
    }

    RegistersEntity prodInstRegister = registerRepository.findByProductInstanceIdAndIsMainIsTrueAndEndDateIsNull(prodInstId);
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

  private BigDecimal getCurrencyAmountForResponse(RequestDetailsDto requestDetails, UUID prodInstId) {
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
    return amount;
  }

  private void setError(RequestDetailsDto requestDetails, ProductDto productDto, String error) {
    productDto.setBlockResult(ResponseResultType.ERROR);
    productDto.setErrorDescription(error);
    productDto.setBlockDate(timeService.getCurrentInstant());

    String mdmId = requestDetails.getClientId();
    log.error("{}\nДетали: mdmId = {}, productId = {}", error, mdmId, productDto.getProductId());
  }

  private AccountDto processBlockOnAccount(AccountDto accountDto) {
    AccountDto result = objectUtils.clone(accountDto);
    result.setBlockResult(ResponseResultType.ERROR);
    result.setErrorDescription(E918.message());
    return result;
  }

  private CardDto processBlockOnCard(CardDto cardDto) {
    CardDto result = objectUtils.clone(cardDto);
    result.setBlockResult(ResponseResultType.ERROR);
    result.setErrorDescription(E918.message());
    return result;
  }
}
