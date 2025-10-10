package ru.vtb.rtls.ppsa.block.service.api.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.vtb.ppsa.block.ProductInstanceBlockType;
import ru.vtb.ppsa.block.model.dto.base.AccountDto;
import ru.vtb.ppsa.block.model.dto.base.BlockingStatus;
import ru.vtb.ppsa.block.model.dto.blocking.request.arrest.ArrestProductInstanceBlockDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.arrest.ArrestRequestDataDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.arrest.ArrestRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.cancel.CancelRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.change.ChangeReqDataDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.change.ChangeReqDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.change.ChangeReqProductInstanceBlockDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.common.CommonArrestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.common.CommonBlockingRequestDataDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.suspension.SuspensionCourtBankruptDataDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.suspension.SuspensionCourtBankruptDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.suspension.SuspensionCourtBankruptProdInstBlockDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.techarrest.TechArrestProductInstanceBlockDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.techarrest.TechArrestRequestDataDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.techarrest.TechArrestRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.BlockingResponseDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.ProductInstanceAccountDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.ProductInstanceBlockResponseDto;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;
import ru.vtb.rtls.ppsa.block.service.api.dto.BlockingResultsDto;
import ru.vtb.rtls.ppsa.block.service.api.exception.BusinessServiceException;
import ru.vtb.rtls.ppsa.block.service.api.exception.FasException;
import ru.vtb.rtls.ppsa.block.service.api.mapper.BlockingEventMapper;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockFlagsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqRegistersRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqRegistersValueRepository;
import ru.vtb.rtls.ppsa.block.service.api.service.validator.BlockingRequestValidator;
import ru.vtb.rtls.ppsa.dbmodel.enums.BalanceTypeValues;
import ru.vtb.rtls.ppsa.dbmodel.enums.RecordStatus;
import ru.vtb.rtls.ppsa.dbmodel.enums.SubAccountTypeValues;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceBlocksEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceFlagsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegisterValuesEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegistersEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static ru.vtb.ppsa.block.model.dto.base.BlockingStatus.CLOSED;
import static ru.vtb.ppsa.block.model.dto.base.OperationDirectionDto.DEC;
import static ru.vtb.ppsa.block.model.dto.base.OperationDirectionDto.INC;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E800;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E907;
import static ru.vtb.rtls.ppsa.block.service.api.metric.BlockMetricNames.CREATE_TECH_ARREST;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constants.CurrencyCodes.RUB;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constants.Systems.OCBA;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constants.Systems.PPSA;

@Slf4j
@Service
@RequiredArgsConstructor
public class BlockingService {

  private static final String INCR_HAS_BLOCK = "incrHasBlock";
  private static final String DECR_HAS_BLOCK = "decrHasBlock";
  private static final String INCR_HAS_LOCK = "incrHasLock";
  private static final String DECR_HAS_LOCK = "decrHasLock";
  private static final String CREATE_ARREST = "[createArrest]";
  private static final String CANCEL = "[cancel]";
  private static final String CHANGE = "[change]";
  private static final String UPDATE = "UPDATE";
  private static final String TECHARREST = "techarrest";
  private static final String ARREST = "arrest_id";
  private static final String CREATE_SUSPENSION_COURT_BANKRUPT = "[createSuspensionCourtBankrupt]";

  private final BlockingRequestValidator blockingRequestValidator;
  private final JooqProductInstanceBlockRepository jooqProductInstanceBlockRepository;
  private final JooqRegistersRepository jooqRegistersRepository;
  private final JooqProductInstanceBlockFlagsRepository jooqProductInstanceFlagsRepository;
  private final JooqRegistersValueRepository jooqRegistersValueRepository;
  private final BlockingEventMapper mapper;
  private final TimeService timeService;

  @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = RuntimeException.class)
  public BlockingResultsDto<BlockingResponseDto> createArrest(ArrestRequestDto createArrestReqData,
                                                              ProductInstanceEntity productInstance) {
    ArrestRequestDataDto data = createArrestReqData.getData();
    if (data.getProductInstanceBlock().getAmount().getValue().compareTo(BigDecimal.valueOf(0)) < 0
        || data.getProductInstanceBlock().getLwf()) {
      throw new BusinessServiceException(E800, ", поле Amount меньше 0 или поле Lwf = true");
    }
    UUID prodInstId = UUID.fromString(data.getId());
    blockingRequestValidator.validateArrest(createArrestReqData, productInstance);
    ArrestProductInstanceBlockDto requestProductInstanceBlock = data.getProductInstanceBlock();
    ProductInstanceBlocksEntity productInstanceBlock = createProdInstBlockArrest(productInstance, requestProductInstanceBlock);
    ProductInstanceFlagsEntity productInstancesFlag = getProdInstFlagWithIncrHasBlock(prodInstId, false);
    if (productInstancesFlag != null) {
      saveBlockWithFlag(productInstanceBlock, productInstancesFlag);
    } else {
      saveBlock(productInstanceBlock);
    }
    ProductInstanceAccountDto productInstanceAccountDto = getProdInstAccount(prodInstId);
    //TODO что за метод
    // BigDecimal heldAmount = getHeldAmount(prodInstId, requestProductInstanceBlock.getId());
    //TODO что за апдейт
    createSubRegister(prodInstId);
    OffsetDateTime executeDate = timeService.toOffsetDateTime(productInstanceBlock.getStartDate());
    return new BlockingResultsDto<>(productInstance, (getProdInstBlockRespDtoWithHeldAmt(data, null,
        null, executeDate, productInstanceAccountDto)));
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = RuntimeException.class)
  public BlockingResultsDto<BlockingResponseDto> createTechArrest(TechArrestRequestDto createTechArrestReqData,
                                                                  ProductInstanceEntity productInstance) {
    TechArrestRequestDataDto data = createTechArrestReqData.getData();
    if (data.getProductInstanceBlock().getAmount().getValue().compareTo(BigDecimal.valueOf(0)) < 0
        || data.getProductInstanceBlock().getLwf()) {
      throw new BusinessServiceException(E800, ", поле Amount меньше 0 или поле Lwf = true");
    }
    UUID prodInstId = UUID.fromString(data.getId());
    blockingRequestValidator.validateTechArrest(createTechArrestReqData, productInstance);
    TechArrestProductInstanceBlockDto requestProductInstanceBlock = data.getProductInstanceBlock();
    ProductInstanceBlocksEntity productInstanceBlock = createProdInstBlockTechArrest(productInstance, requestProductInstanceBlock);
    ProductInstanceFlagsEntity productInstancesFlag = getProdInstFlagWithIncrHasBlock(prodInstId, false);
    if (productInstancesFlag != null) {
      saveBlockWithFlag(productInstanceBlock, productInstancesFlag);
    } else {
      saveBlock(productInstanceBlock);
    }
    ProductInstanceAccountDto productInstanceAccountDto = getProdInstAccount(prodInstId);
    //TODO что за метод
    // BigDecimal heldAmount = getHeldAmount(prodInstId, requestProductInstanceBlock.getId());
    //TODO что за апдейт
    createSubRegister(prodInstId);
    OffsetDateTime executeDate = timeService.toOffsetDateTime(productInstanceBlock.getStartDate());
    return new BlockingResultsDto<>(productInstance,
        getProdInstBlockRespDto(
            data,
            executeDate,
            productInstanceAccountDto));
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = FasException.class)
  public BlockingResultsDto<BlockingResponseDto> change(ChangeReqDto changeReqDto,
                                       ProductInstanceEntity productInstance) {
    ChangeReqDataDto requestData = changeReqDto.getData();
    UUID prodInstId = UUID.fromString(requestData.getId());
    ChangeReqProductInstanceBlockDto productInstanceBlock = requestData.getProductInstanceBlock();
    ProductInstanceBlocksEntity productInstanceBlockGet = blockingRequestValidator.validateChangeRequest(changeReqDto, productInstance);
    ProductInstanceBlocksEntity savedBlock = createAndSaveProdInstBlockChange(
        productInstance, productInstanceBlock, productInstanceBlockGet);
    createSubRegister(prodInstId);
    OffsetDateTime executeDate = timeService.toOffsetDateTime(savedBlock.getStartDate());
    ProductInstanceAccountDto respAccountDto = getProdInstAccount(prodInstId);

    return new BlockingResultsDto<>(productInstance, getProdInstBlockRespDto(requestData, executeDate, respAccountDto));
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = FasException.class)
  public BlockingResultsDto<BlockingResponseDto> cancelRequest(CancelRequestDto requestData,
                                                               ProductInstanceEntity productInstance) {
    CommonBlockingRequestDataDto data = requestData.getData();
    UUID prodInstId = UUID.fromString(data.getId());
    ProductInstanceBlocksEntity fetchedProdInstBlock = blockingRequestValidator.validateCancelRequest(requestData);
    ProductInstanceBlocksEntity savedBlock = createAndSaveProdInstBlockCancel(fetchedProdInstBlock, productInstance);
    ProductInstanceAccountDto respAccountDto = getProdInstAccount(prodInstId);
    createSubRegister(prodInstId);
    OffsetDateTime executeDate = timeService.toOffsetDateTime(savedBlock.getEndDate());
    return new BlockingResultsDto<>(productInstance,
        getProdInstBlockRespDto(
            data,
            executeDate,
            respAccountDto));
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = FasException.class)
  public BlockingResultsDto<BlockingResponseDto> suspensionRequest(
      SuspensionCourtBankruptDto requestData,
      ProductInstanceEntity productInstance,
      List<ProductInstanceBlockType> types
  ) {
    blockingRequestValidator.validateSuspension(requestData, types);
    createSubRegister(productInstance.getId());
    return createAndSaveCourtSuspensionBankrupt(requestData, productInstance);
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = FasException.class)
  public BlockingResultsDto<BlockingResponseDto> bankruptRequest(
      SuspensionCourtBankruptDto requestData,
      ProductInstanceEntity productInstance,
      List<ProductInstanceBlockType> types
  ) {
    blockingRequestValidator.validateBankrupt(requestData, types);
    createSubRegister(productInstance.getId());
    return createAndSaveCourtSuspensionBankrupt(requestData, productInstance);
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = FasException.class)
  public BlockingResultsDto<BlockingResponseDto> courtRequest(
      SuspensionCourtBankruptDto requestData,
      ProductInstanceEntity productInstance,
      List<ProductInstanceBlockType> types
  ) {
    blockingRequestValidator.validateCourt(requestData, types);
    createSubRegister(productInstance.getId());
    return createAndSaveCourtSuspensionBankrupt(requestData, productInstance);
  }

  public void createSubRegister(UUID productInstanceId) {
    BigDecimal heldAmount = jooqProductInstanceFlagsRepository.getHeldBalance(productInstanceId);
    RegistersEntity subRegister = jooqRegistersRepository
            .findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(productInstanceId, false);
    if (subRegister == null) {
      RegistersEntity mainRegister = jooqRegistersRepository
              .findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(productInstanceId, true);
      subRegister = generateSubRegisterFromRegister(mainRegister);
      jooqRegistersRepository.save(subRegister);
    }
    createSubRegisterValue(subRegister, heldAmount);
  }

  private void createSubRegisterValue(RegistersEntity subRegister, BigDecimal heldAmount) {
    RegisterValuesEntity subRegisterValue = jooqRegistersValueRepository.findByRegisterIdAndBusinessDayNow(subRegister.getId());
    if (subRegisterValue == null) {
      subRegisterValue = new RegisterValuesEntity()
              .setId(UUID.randomUUID())
              .setRegisterId(subRegister.getId())
              .setValue(heldAmount)
              .setProductInstanceId(subRegister.getProductInstanceId())
              .setRecordStatus(RecordStatus.CREATED)
              .setType(BalanceTypeValues.AVAILABLE)
              .setBusinessDay(LocalDate.now())
              .setCalculationTime(timeService.getCurrentInstant());
      jooqRegistersValueRepository.save(subRegisterValue);
    } else {
      subRegisterValue.setValue(heldAmount)
              .setCalculationTime(timeService.getCurrentInstant());
      jooqRegistersValueRepository.update(subRegisterValue);
    }
  }

  private RegistersEntity generateSubRegisterFromRegister(RegistersEntity register) {
    return new RegistersEntity().setId(UUID.randomUUID())
            .setProductInstanceId(register.getProductInstanceId())
            .setSubRegisterType(SubAccountTypeValues.BLOCKED_SUMM)
            .setMainRegisterId(register.getId())
            .setStatus(register.getStatus())
            .setAccGlobalId(register.getAccGlobalId())
            .setAccNumber(register.getAccNumber())
            .setDictCurrency(register.getDictCurrency())
            .setDictGsRegtypes(register.getDictGsRegtypes())
            .setEndDate(register.getEndDate())
            .setStartDate(register.getStartDate());
  }

  public void saveBlockWithFlag(ProductInstanceBlocksEntity productInstanceBlock, ProductInstanceFlagsEntity productInstancesFlag) {
    jooqProductInstanceBlockRepository.save(productInstanceBlock);
    jooqProductInstanceFlagsRepository.update(productInstancesFlag);
  }

  public void updateBlockWithFlag(ProductInstanceBlocksEntity productInstanceBlock, ProductInstanceFlagsEntity productInstancesFlag) {
    jooqProductInstanceBlockRepository.update(productInstanceBlock);
    jooqProductInstanceFlagsRepository.update(productInstancesFlag);
  }

  private BlockingResultsDto<BlockingResponseDto> createAndSaveCourtSuspensionBankrupt(
      SuspensionCourtBankruptDto requestData,
      ProductInstanceEntity productInstance
  ) {
    SuspensionCourtBankruptDataDto data = requestData.getData();
    UUID prodInstId = UUID.fromString(data.getId());

    SuspensionCourtBankruptProdInstBlockDto reqBlock = data.getProductInstanceBlock();

    ProductInstanceBlocksEntity productInstanceBlock =
        createProdInstBlockSuspensionCourtBankrupt(productInstance, reqBlock);

    ProductInstanceFlagsEntity productInstancesFlag = getProdInstFlagWithIncrHasLock(prodInstId, false);
    if (productInstancesFlag != null) {
      saveBlockWithFlag(productInstanceBlock, productInstancesFlag);
    } else {
      saveBlock(productInstanceBlock);
    }

    ProductInstanceAccountDto respAccountDto = getProdInstAccount(prodInstId);
    OffsetDateTime executeDate = timeService.toOffsetDateTime(productInstanceBlock.getStartDate());

    return new BlockingResultsDto<>(
        productInstance,
        getProdInstBlockRespDto(data, executeDate, respAccountDto)
    );
  }

  public ProductInstanceBlocksEntity createAndSaveProdInstBlockChange(ProductInstanceEntity productInstance,
                                                                      ChangeReqProductInstanceBlockDto reqProdInstBlock,
                                                                      ProductInstanceBlocksEntity fetchedProdInstBlock) {
    BigDecimal zeroBigDecimal = BigDecimal.ZERO;

    if (BlockingStatus.ACTIVATED.getName().equals(fetchedProdInstBlock.getStatus())) {
      BigDecimal blockAmount = fetchedProdInstBlock.getBlockAmount();

      // Activated+decrease+amount>0
      if (DEC.getFullName().equalsIgnoreCase(reqProdInstBlock.getDirection())) {
        blockAmount = blockAmount.subtract(reqProdInstBlock.getAmount().getValue());

        if (blockAmount.compareTo(zeroBigDecimal) <= 0) {
          //TODO добавить текущую сумму в ошибку
          throw new BusinessServiceException(E907, "текущее значение суммы: " + blockAmount);
        } else {
          fetchedProdInstBlock.setEndDate(timeService.getCurrentInstant());
          fetchedProdInstBlock.setStatus(CLOSED.getName());
          ProductInstanceBlocksEntity clonedBlock =
              cloneActiveProductInstanceBlock(
                  fetchedProdInstBlock, reqProdInstBlock, productInstance, blockAmount
              );
          saveBlocks(clonedBlock);
          updateBlocks(fetchedProdInstBlock);
          return clonedBlock;
        }

        //Activated+increase+amount>0
      } else if (INC.getFullName().equalsIgnoreCase(reqProdInstBlock.getDirection())) {
        blockAmount = blockAmount.add(reqProdInstBlock.getAmount().getValue());
        fetchedProdInstBlock.setEndDate(timeService.getCurrentInstant());
        fetchedProdInstBlock.setStatus(CLOSED.getName());
        ProductInstanceBlocksEntity clonedBlock =
            cloneActiveProductInstanceBlock(
                fetchedProdInstBlock, reqProdInstBlock, productInstance, blockAmount
            );
        saveBlocks(clonedBlock);
        updateBlocks(fetchedProdInstBlock);
        return clonedBlock;
        //Activated+empty+amount=0
      } else if (reqProdInstBlock.getDirection() == null || UPDATE.equalsIgnoreCase(reqProdInstBlock.getDirection())) {
        fetchedProdInstBlock.setEndDate(timeService.getCurrentInstant());
        fetchedProdInstBlock.setStatus(CLOSED.getName());
        ProductInstanceBlocksEntity clonedBlock =
            cloneActiveProductInstanceBlock(
                fetchedProdInstBlock, reqProdInstBlock, productInstance,
                reqProdInstBlock.getAmount().getValue()
            );
        saveBlocks(clonedBlock);
        updateBlocks(fetchedProdInstBlock);
        return clonedBlock;
      }
    }
    return fetchedProdInstBlock;
  }

  public void saveBlocks(ProductInstanceBlocksEntity productInstanceBlocks) {
    jooqProductInstanceBlockRepository.save(productInstanceBlocks);
  }

  public void updateBlocks(ProductInstanceBlocksEntity productInstanceBlocks) {
    jooqProductInstanceBlockRepository.updateById(
        productInstanceBlocks.getId(),
        productInstanceBlocks.getStatus(),
        productInstanceBlocks.getEndDate()
    );
  }

  public ProductInstanceFlagsEntity getProdInstFlagWithIncrHasBlock(UUID prodInstId, boolean initNewFlag) {
    return getProdInstFlag(prodInstId, INCR_HAS_BLOCK, initNewFlag);
  }

  public ProductInstanceFlagsEntity getProdInstFlagWithDecrHasBlock(UUID prodInstId, boolean initNewFlag) {
    return getProdInstFlag(prodInstId, DECR_HAS_BLOCK, initNewFlag);
  }

  public ProductInstanceFlagsEntity getProdInstFlagWithIncrHasLock(UUID prodInstId, boolean initNewFlag) {
    return getProdInstFlag(prodInstId, INCR_HAS_LOCK, initNewFlag);
  }

  public ProductInstanceFlagsEntity getProdInstFlagWithDecrHasLock(UUID prodInstId, boolean initNewFlag) {
    return getProdInstFlag(prodInstId, DECR_HAS_LOCK, initNewFlag);
  }

  public ProductInstanceFlagsEntity getFlagByProductInstanceId(UUID prodInstId) {
    return jooqProductInstanceFlagsRepository.getByProductInstanceId(prodInstId);
  }

  private void saveBlockAndDecrementFlag(ProductInstanceBlocksEntity fetchedProdInstBlock, ProductInstanceEntity productInstance) {
    ProductInstanceFlagsEntity productInstancesFlag;
    if (isBlockTypeBelongsToParentType(fetchedProdInstBlock.getBlockType(), ARREST)
            || isBlockTypeBelongsToParentType(fetchedProdInstBlock.getBlockType(), TECHARREST)) {
      productInstancesFlag = getProdInstFlagWithDecrHasBlock(productInstance.getId(), false);
    } else {
      productInstancesFlag = getProdInstFlagWithDecrHasLock(productInstance.getId(), false);
    }
    if (productInstancesFlag != null) {
      updateBlockWithFlag(fetchedProdInstBlock, productInstancesFlag);
    } else {
      updateBlocks(fetchedProdInstBlock);
    }
  }

  private boolean isBlockTypeBelongsToParentType(String blockType, String parentType) {
    return blockType.toLowerCase(Locale.ROOT).startsWith(parentType);
  }

  private ProductInstanceFlagsEntity getProdInstFlag(UUID prodInstId, String direction, boolean initNewFlag) {
    ProductInstanceFlagsEntity productInstancesFlag = getFlagByProductInstanceId(prodInstId);
    if (productInstancesFlag == null) {
      if (initNewFlag && INCR_HAS_BLOCK.equals(direction)) {
        // productInstanceFlagService.initByProductInstanceIdAndBlockType(prodInstId, BlockType.BLOCK);
      } else if (initNewFlag && INCR_HAS_LOCK.equals(direction)) {
        //productInstanceFlagService.initByProductInstanceIdAndBlockType(prodInstId, BlockType.LOCK));
      } else {
        log.error("Не найден productInstanceFlag для продукта: {}", prodInstId);
        //TODO BusinessServiceException(E2112) (Кидать ошибку когда подключим библиотеку расчетов)
      }
    } else {
      Integer hasBlock = productInstancesFlag.getHasBlock();
      Integer hasLock = productInstancesFlag.getHasLock();
      switch (direction) {
        case INCR_HAS_BLOCK -> productInstancesFlag.setHasBlock(++hasBlock);
        case DECR_HAS_BLOCK -> {
          int safeValue = getSafeFlagValue(direction, --hasBlock);
          productInstancesFlag.setHasBlock(safeValue);
        }
        case INCR_HAS_LOCK -> productInstancesFlag.setHasLock(++hasLock);
        case DECR_HAS_LOCK -> {
          int safeValue = getSafeFlagValue(direction, --hasLock);
          productInstancesFlag.setHasLock(safeValue);
        }
        default -> {
        }
      }
    }
    return productInstancesFlag;
  }

  private Integer getSafeFlagValue(String direction, Integer value) {
    if (value < 0) {
      log.error("Попытка изменить значение поля таблицы флагов на отрицательное! Направление изменения {}", direction);
      return 0;
    }
    return value;
  }

  private ProductInstanceBlocksEntity cloneActiveProductInstanceBlock(
      ProductInstanceBlocksEntity fetchedProdInstBlock, ChangeReqProductInstanceBlockDto reqProdInstBlock,
      ProductInstanceEntity productInstance, BigDecimal blockAmount
  ) {
    ProductInstanceBlocksEntity clonedBlock = mapper.mapProdInstBlock(fetchedProdInstBlock);
    if (reqProdInstBlock != null) {
      clonedBlock.setBlockGuid(UUID.fromString(reqProdInstBlock.getId()));
    }
    clonedBlock.setProductInstanceId(productInstance.getId());
    clonedBlock.setStatus(BlockingStatus.ACTIVATED.getName());
    clonedBlock.setStartDate(timeService.getCurrentInstant());
    clonedBlock.setEndDate(null);
    clonedBlock.setBlockAmount(blockAmount);
    clonedBlock.setDictCurrencyValue(RUB);
    return clonedBlock;
  }

  /**
   * HELDRV - постобработка блокировок.
   */
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void performBlockPostProcessing(UUID productId, String taskId) {
    // TODO
  }

  public void saveBlock(ProductInstanceBlocksEntity productInstanceBlock) {
    jooqProductInstanceBlockRepository.save(productInstanceBlock);
  }

  public BlockingResponseDto getProdInstBlockRespDto(TechArrestRequestDataDto reqData,
                                                     OffsetDateTime executeDate,
                                                     ProductInstanceAccountDto accountDto) {

    ProductInstanceBlockResponseDto blockDto = new ProductInstanceBlockResponseDto();
    blockDto.setId(reqData.getProductInstanceBlock().getId());
    blockDto.setSystem(reqData.getProductInstanceBlock().getSystem());

    return new BlockingResponseDto(
        reqData.getId(),
        PPSA,
        executeDate,
        accountDto,
        blockDto
    );
  }

  public BlockingResponseDto getProdInstBlockRespDto(CommonBlockingRequestDataDto reqData,
                                                     OffsetDateTime executeDate,
                                                     ProductInstanceAccountDto accountDto) {

    ProductInstanceBlockResponseDto blockDto = new ProductInstanceBlockResponseDto();
    blockDto.setId(reqData.getProductInstanceBlock().getId());
    blockDto.setSystem(reqData.getProductInstanceBlock().getSystem());

    return new BlockingResponseDto(
        reqData.getId(),
        PPSA,
        executeDate,
        accountDto,
        blockDto
    );
  }

  public BlockingResponseDto getProdInstBlockRespDto(ChangeReqDataDto reqData,
                                                     OffsetDateTime executeDate,
                                                     ProductInstanceAccountDto accountDto) {

    ProductInstanceBlockResponseDto blockDto = new ProductInstanceBlockResponseDto();
    blockDto.setId(reqData.getProductInstanceBlock().getId());
    blockDto.setSystem(reqData.getProductInstanceBlock().getSystem());

    return (new BlockingResponseDto(
        reqData.getId(),
        PPSA,
        executeDate,
        accountDto,
        blockDto
    ));
  }

  public BlockingResponseDto getProdInstBlockRespDto(SuspensionCourtBankruptDataDto reqData,
                                                     OffsetDateTime executeDate,
                                                     ProductInstanceAccountDto accountDto) {

    ProductInstanceBlockResponseDto blockDto = new ProductInstanceBlockResponseDto();
    blockDto.setId(reqData.getProductInstanceBlock().getId());
    blockDto.setSystem(reqData.getProductInstanceBlock().getSystem());

    return new BlockingResponseDto(
        reqData.getId(),
        PPSA,
        executeDate,
        accountDto,
        blockDto
    );
  }

  public BlockingResponseDto getProdInstBlockRespDtoWithHeldAmt(ArrestRequestDataDto createArrestReqData,
                                                                BigDecimal heldAmount, String curr, OffsetDateTime executeDate,
                                                                ProductInstanceAccountDto accountDto) {
    BlockingResponseDto blockingResponseDataDto = new BlockingResponseDto();
    blockingResponseDataDto.setId(createArrestReqData.getId());
    blockingResponseDataDto.setSystem(PPSA);
    blockingResponseDataDto.setExecuteDate(executeDate);
    blockingResponseDataDto.setProductInstanceAccountDto(accountDto);
    ProductInstanceBlockResponseDto productInstanceBlockDto = new ProductInstanceBlockResponseDto();
    productInstanceBlockDto.setId(createArrestReqData.getProductInstanceBlock().getId());
    productInstanceBlockDto.setSystem(createArrestReqData.getProductInstanceBlock().getSystem());
    blockingResponseDataDto.setProductInstanceBlock(productInstanceBlockDto);
    return blockingResponseDataDto;
  }

  public ProductInstanceBlocksEntity createAndSaveProdInstBlockCancel(
          ProductInstanceBlocksEntity fetchedProdInstBlock,
          ProductInstanceEntity productInstance
  ) {
    //Status Activated
    if (BlockingStatus.ACTIVATED.getName().equals(fetchedProdInstBlock.getStatus())) {
      fetchedProdInstBlock.setEndDate(timeService.getCurrentInstant());
      fetchedProdInstBlock.setStatus(CLOSED.getName());
      saveBlockAndDecrementFlag(fetchedProdInstBlock, productInstance);
    }
    return fetchedProdInstBlock;
  }

  public ProductInstanceAccountDto getProdInstAccount(UUID productInstanceId) {
    RegistersEntity register = jooqRegistersRepository
            .findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(productInstanceId, true);
    ProductInstanceAccountDto productInstanceAccountDto = new ProductInstanceAccountDto();
    AccountDto accountDto = new AccountDto();
    accountDto.setSystem(OCBA);
    accountDto.setId(String.valueOf(register.getAccGlobalId()));
    productInstanceAccountDto.setAccountDto(accountDto);
    productInstanceAccountDto.setId(String.valueOf(register.getId()));
    productInstanceAccountDto.setSystem(PPSA);
    return productInstanceAccountDto;
  }

  public ProductInstanceBlocksEntity createProdInstBlockArrest(ProductInstanceEntity productInstance,
                                                               ArrestProductInstanceBlockDto requestProductInstanceBlock) {
    ProductInstanceBlocksEntity productInstanceBlock = getProductInstanceBlockArrestCommon(productInstance, requestProductInstanceBlock,
        CREATE_ARREST);
    productInstanceBlock.setBlockKind(requestProductInstanceBlock.getClassDto());
    return productInstanceBlock;
  }

  public ProductInstanceBlocksEntity createProdInstBlockTechArrest(ProductInstanceEntity productInstance,
                                                                   TechArrestProductInstanceBlockDto requestProductInstanceBlock) {
    return getProductInstanceBlockArrestCommon(productInstance, requestProductInstanceBlock, CREATE_TECH_ARREST);
  }

  private ProductInstanceBlocksEntity getProductInstanceBlockArrestCommon(
      ProductInstanceEntity productInstance,
      CommonArrestDto requestProductInstanceBlock,
      String methodName) {
    ProductInstanceBlocksEntity productInstanceBlock = getProductInstanceBlockCommon(
        productInstance, methodName);
    productInstanceBlock.setBlockGuid(UUID.fromString(requestProductInstanceBlock.getId()));
    productInstanceBlock.setSystem(requestProductInstanceBlock.getSystem());
    productInstanceBlock.setK1(requestProductInstanceBlock.getK1());
    productInstanceBlock.setK2(requestProductInstanceBlock.getK2());
    productInstanceBlock.setK3(requestProductInstanceBlock.getK3());
    productInstanceBlock.setBlockType(requestProductInstanceBlock.getType());
    productInstanceBlock.setDictCurrencyValue(requestProductInstanceBlock.getAmount().getCurrency());
    productInstanceBlock.setBlockAmount(requestProductInstanceBlock.getAmount().getValue());
    productInstanceBlock.setPriority(requestProductInstanceBlock.getCnt());
    productInstanceBlock.setLwf(requestProductInstanceBlock.getLwf());
    productInstanceBlock.setIgnor229fz(requestProductInstanceBlock.getIgnor229Fz());
    return productInstanceBlock;
  }

  private ProductInstanceBlocksEntity getProductInstanceBlockCommon(ProductInstanceEntity productInstance,
                                                                    String methodName) {
    ProductInstanceBlocksEntity productInstanceBlock = new ProductInstanceBlocksEntity();
    productInstanceBlock.setProductInstanceId(productInstance.getId());
    productInstanceBlock.setStatus(BlockingStatus.ACTIVATED.getName());
    //TODO productInstance.getClassId() в 2193 нужно корректно поставить для 2194
    productInstanceBlock.setDictCurrencyValue(RUB);
    productInstanceBlock.setStartDate(timeService.getCurrentInstant());
    productInstanceBlock.setFirstBlock(timeService.getCurrentInstant());
    return productInstanceBlock;
  }

  private ProductInstanceBlocksEntity createProdInstBlockSuspensionCourtBankrupt(ProductInstanceEntity productInstance,
                                                                                 SuspensionCourtBankruptProdInstBlockDto prodInstBlockDto) {
    ProductInstanceBlocksEntity productInstanceBlock =
        getProductInstanceBlockCommon(productInstance, CREATE_SUSPENSION_COURT_BANKRUPT);
    productInstanceBlock.setBlockGuid(UUID.fromString(prodInstBlockDto.getId()));
    productInstanceBlock.setSystem(prodInstBlockDto.getSystem());
    productInstanceBlock.setBlockType(prodInstBlockDto.getType());
    return productInstanceBlock;
  }
}
