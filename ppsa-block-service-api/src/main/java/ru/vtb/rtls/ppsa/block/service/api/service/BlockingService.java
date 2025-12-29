package ru.vtb.rtls.ppsa.block.service.api.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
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
import ru.vtb.ppsa.block.model.dto.blocking.response.AmountResponseDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.BlockingResponseDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.ProductInstanceAccountDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.ProductInstanceBlockResponseDto;
import ru.vtb.rtls.ppsa.api.generator.exception.PpsaBusinessException;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;
import ru.vtb.rtls.ppsa.block.service.api.dto.BlockingResultsDto;
import ru.vtb.rtls.ppsa.block.service.api.exception.FasException;
import ru.vtb.rtls.ppsa.block.service.api.mapper.BlockingEventMapper;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockFlagsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqRegisterValueRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqRegistersRepository;
import ru.vtb.rtls.ppsa.block.service.api.service.validator.BlockingRequestValidator;
import ru.vtb.rtls.ppsa.calcbalance.model.dto.AvailableBalanceDto;
import ru.vtb.rtls.ppsa.calcbalance.service.CalcBalanceBalanceAvailableService;
import ru.vtb.rtls.ppsa.calcbalance.service.CalcBalanceHeldAmountService;
import ru.vtb.rtls.ppsa.calcbalance.service.CalcBalancePostBlockService;
import ru.vtb.rtls.ppsa.dbmodel.enums.BalanceTypeValues;
import ru.vtb.rtls.ppsa.dbmodel.enums.BlockType;
import ru.vtb.rtls.ppsa.dbmodel.enums.RecordStatus;
import ru.vtb.rtls.ppsa.dbmodel.enums.SubAccountTypeValues;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceBlocksEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceFlagsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegisterValuesEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegistersEntity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

import static ru.vtb.ppsa.block.model.dto.base.BlockingStatus.CLOSED;
import static ru.vtb.ppsa.block.model.dto.base.OperationDirectionDto.DEC;
import static ru.vtb.ppsa.block.model.dto.base.OperationDirectionDto.INC;
import static ru.vtb.ppsa.block.model.dto.base.OperationDirectionDto.UPDATE;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E1630;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E914;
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

  private final BlockingRequestValidator blockingRequestValidator;
  private final JooqProductInstanceBlockRepository jooqProductInstanceBlockRepository;
  private final JooqRegistersRepository jooqRegistersRepository;
  private final JooqProductInstanceRepository jooqProductInstanceRepository;
  private final JooqProductInstanceBlockFlagsRepository jooqProductInstanceFlagsRepository;
  private final JooqRegisterValueRepository jooqRegistersValueRepository;
  private final BlockingEventMapper mapper;
  private final TimeService timeService;
  private final CalcBalanceBalanceAvailableService calcBalanceAvailableService;
  private final CalcBalancePostBlockService calcBalancePostBlockService;
  private final CalcBalanceHeldAmountService calcBalanceHeldAmountService;

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public BlockingResultsDto<BlockingResponseDto> createArrest(ArrestRequestDto createArrestReqData,
                                                              ProductInstanceEntity productInstance) {
    ArrestRequestDataDto data = createArrestReqData.getData();
    UUID prodInstId = UUID.fromString(data.getId());
    blockingRequestValidator.validateArrest(createArrestReqData, productInstance);
    ArrestProductInstanceBlockDto requestProductInstanceBlock = data.getProductInstanceBlock();
    ProductInstanceBlocksEntity productInstanceBlock = createProdInstBlockArrest(productInstance, requestProductInstanceBlock);
    ProductInstanceFlagsEntity productInstancesFlag = getProdInstFlagWithIncrHasBlock(prodInstId, false);

    saveBlockWithFlag(productInstanceBlock, productInstancesFlag);

    ProductInstanceAccountDto productInstanceAccountDto = getProdInstAccount(prodInstId);
    OffsetDateTime executeDate = timeService.toOffsetDateTime(productInstanceBlock.getStartDate());
    BigDecimal heldAmount = getHeldAmount(prodInstId, requestProductInstanceBlock.getId());
    return new BlockingResultsDto<>(productInstance, (getProdInstBlockRespDtoWithHeldAmt(
        data.getId(), requestProductInstanceBlock.getId(),
        requestProductInstanceBlock.getSystem(), heldAmount, RUB, executeDate, productInstanceAccountDto))
    );
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public BlockingResultsDto<BlockingResponseDto> createTechArrest(TechArrestRequestDto createTechArrestReqData,
                                                                  ProductInstanceEntity productInstance) {
    TechArrestRequestDataDto data = createTechArrestReqData.getData();
    UUID prodInstId = UUID.fromString(data.getId());
    blockingRequestValidator.validateTechArrest(createTechArrestReqData, productInstance);
    TechArrestProductInstanceBlockDto requestProductInstanceBlock = data.getProductInstanceBlock();
    ProductInstanceBlocksEntity productInstanceBlock = createProdInstBlockTechArrest(productInstance, requestProductInstanceBlock);
    ProductInstanceFlagsEntity productInstancesFlag = getProdInstFlagWithIncrHasBlock(prodInstId, false);

    saveBlockWithFlag(productInstanceBlock, productInstancesFlag);

    ProductInstanceAccountDto productInstanceAccountDto = getProdInstAccount(prodInstId);
    OffsetDateTime executeDate = timeService.toOffsetDateTime(productInstanceBlock.getStartDate());
    BigDecimal heldAmount = getHeldAmount(prodInstId, requestProductInstanceBlock.getId());
    return new BlockingResultsDto<>(productInstance, (getProdInstBlockRespDtoWithHeldAmt(
        data.getId(), requestProductInstanceBlock.getId(),
        requestProductInstanceBlock.getSystem(), heldAmount, RUB, executeDate, productInstanceAccountDto))
    );
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public BlockingResultsDto<BlockingResponseDto> change(ChangeReqDto changeReqDto,
                                                        ProductInstanceEntity productInstance) {
    ChangeReqDataDto requestData = changeReqDto.getData();
    UUID prodInstId = UUID.fromString(requestData.getId());
    ChangeReqProductInstanceBlockDto productInstanceBlock = requestData.getProductInstanceBlock();
    ProductInstanceBlocksEntity productInstanceBlockGet = blockingRequestValidator.validateChangeRequest(changeReqDto, productInstance);
    ProductInstanceBlocksEntity savedBlock = createAndSaveProdInstBlockChange(
        productInstance, productInstanceBlock, productInstanceBlockGet);
    OffsetDateTime executeDate = timeService.toOffsetDateTime(savedBlock.getStartDate());
    ProductInstanceAccountDto respAccountDto = getProdInstAccount(prodInstId);

    return new BlockingResultsDto<>(productInstance, getProdInstBlockRespDto(requestData, executeDate, respAccountDto));
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public BlockingResultsDto<BlockingResponseDto> cancelRequest(CancelRequestDto requestData,
                                                               ProductInstanceEntity productInstance) {
    CommonBlockingRequestDataDto data = requestData.getData();
    UUID prodInstId = UUID.fromString(data.getId());
    ProductInstanceBlocksEntity fetchedProdInstBlock = blockingRequestValidator.validateCancelRequest(requestData);
    ProductInstanceBlocksEntity savedBlock = createAndSaveProdInstBlockCancel(fetchedProdInstBlock, productInstance);
    ProductInstanceAccountDto respAccountDto = getProdInstAccount(prodInstId);
    OffsetDateTime executeDate = timeService.toOffsetDateTime(savedBlock.getEndDate());
    return new BlockingResultsDto<>(productInstance,
        getProdInstBlockRespDto(
            data,
            executeDate,
            respAccountDto));
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public BlockingResultsDto<BlockingResponseDto> suspensionRequest(
      SuspensionCourtBankruptDto requestData,
      ProductInstanceEntity productInstance
  ) {
    blockingRequestValidator.validateSuspension(requestData);
    return createAndSaveCourtSuspensionBankrupt(requestData, productInstance);
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public BlockingResultsDto<BlockingResponseDto> bankruptRequest(
      SuspensionCourtBankruptDto requestData,
      ProductInstanceEntity productInstance
  ) {
    blockingRequestValidator.validateBankrupt(requestData);
    return createAndSaveCourtSuspensionBankrupt(requestData, productInstance);
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public BlockingResultsDto<BlockingResponseDto> courtRequest(
      SuspensionCourtBankruptDto requestData,
      ProductInstanceEntity productInstance
  ) {
    blockingRequestValidator.validateCourt(requestData);
    return createAndSaveCourtSuspensionBankrupt(requestData, productInstance);
  }

  public void createSubRegister(UUID productInstanceId) {
    BigDecimal heldAmount = jooqProductInstanceFlagsRepository.findHeldBalance(productInstanceId);
    RegistersEntity subRegister = jooqRegistersRepository
        .findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(productInstanceId, false);
    if (subRegister == null) {
      RegistersEntity mainRegister = jooqRegistersRepository
          .findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(productInstanceId, true);
      subRegister = generateSubRegisterFromRegister(mainRegister);
      jooqRegistersRepository.save(subRegister);
    }
    createRegisterValue(subRegister, heldAmount);
  }

  private void createRegisterValue(RegistersEntity register, BigDecimal amount) {
    RegisterValuesEntity registerValueAvailable =
        jooqRegistersValueRepository.findByRegisterIdAndBusinessDayNow(register.getId(), BalanceTypeValues.AVAILABLE);
    if (registerValueAvailable == null) {
      registerValueAvailable = new RegisterValuesEntity()
          .setId(UUID.randomUUID())
          .setRegisterId(register.getId())
          .setValue(amount)
          .setProductInstanceId(register.getProductInstanceId())
          .setRecordStatus(RecordStatus.CREATED)
          .setType(BalanceTypeValues.AVAILABLE)
          .setBusinessDay(LocalDate.now())
          .setCalculationTime(timeService.getCurrentInstant());
      jooqRegistersValueRepository.save(registerValueAvailable);
    } else {
      RegisterValuesEntity registerValueCurrent =
          jooqRegistersValueRepository.findByRegisterIdAndLastBusiness(
              Objects.requireNonNullElse(register.getMainRegisterId(), register.getId()));
      if (registerValueCurrent.getValue().compareTo(amount) >= 0) {
        registerValueAvailable.setValue(amount);
      } else {
        registerValueAvailable.setValue(registerValueCurrent.getValue());
      }
      registerValueAvailable.setCalculationTime(timeService.getCurrentInstant());
      jooqRegistersValueRepository.update(registerValueAvailable);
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
        .setStartDate(LocalDate.now());
  }

  public void saveBlockWithFlag(ProductInstanceBlocksEntity productInstanceBlock, ProductInstanceFlagsEntity productInstancesFlag) {
    jooqProductInstanceBlockRepository.save(productInstanceBlock);
    jooqProductInstanceFlagsRepository.update(productInstancesFlag);
  }

  public void updateBlockWithFlag(ProductInstanceBlocksEntity productInstanceBlock, ProductInstanceFlagsEntity productInstancesFlag) {
    jooqProductInstanceBlockRepository.update(productInstanceBlock);
    jooqProductInstanceFlagsRepository.update(productInstancesFlag);
  }

  public void updateAvailableBalance(UUID productInstanceId) {
    AvailableBalanceDto.AvailableBalanceDtoBuilder builder = AvailableBalanceDto.builder();
    AvailableBalanceDto balanceDto = builder.productInstanceId(productInstanceId).build();

    BigDecimal available = calcBalanceAvailableService.calcBalanceAvailable(balanceDto);

    updateAvailableAmountForRegister(productInstanceId, available);
  }

  public void updateAvailableAmountForRegister(UUID productInstanceId, BigDecimal availableAmount) {
    RegistersEntity mainRegister = jooqRegistersRepository
        .findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(productInstanceId, true);
    createRegisterValue(mainRegister, availableAmount);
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

    saveBlockWithFlag(productInstanceBlock, productInstancesFlag);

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
    Instant nowTime = timeService.getCurrentInstant();

    if (BlockingStatus.SLEEP.getName().equals(fetchedProdInstBlock.getStatus())) {
      ProductInstanceBlocksEntity clonedBlock = cloneActiveProductInstanceBlock(
          fetchedProdInstBlock, null, productInstance, reqProdInstBlock.getAmount().getValue()
      );
      clonedBlock.setSentFas(zeroBigDecimal);

      closeBlock(fetchedProdInstBlock, nowTime);
      ProductInstanceFlagsEntity productInstancesFlag = getProdInstFlagWithIncrHasBlock(productInstance.getId(), false);

      updateBlocks(fetchedProdInstBlock);
      saveBlockWithFlag(clonedBlock, productInstancesFlag);
      return clonedBlock;
    }

    if (BlockingStatus.ACTIVATED.getName().equals(fetchedProdInstBlock.getStatus())) {
      BigDecimal blockAmount = Objects.requireNonNullElse(fetchedProdInstBlock.getBlockAmount(), zeroBigDecimal);
      String direction = reqProdInstBlock.getDirection();

      if (DEC.getFullName().equalsIgnoreCase(direction)) {
        BigDecimal newAmount = blockAmount.subtract(reqProdInstBlock.getAmount().getValue());
        if (newAmount.compareTo(zeroBigDecimal) <= 0) {
          toSleepWithFlag(fetchedProdInstBlock, nowTime, productInstance.getId());
        } else {
          return replaceWithAmount(fetchedProdInstBlock, reqProdInstBlock, productInstance, newAmount, nowTime);
        }
      } else if (INC.getFullName().equalsIgnoreCase(direction)) {
        BigDecimal newAmount = blockAmount.add(reqProdInstBlock.getAmount().getValue());
        return replaceWithAmount(fetchedProdInstBlock, reqProdInstBlock, productInstance, newAmount, nowTime);
      } else if (direction == null || UPDATE.getFullName().equalsIgnoreCase(direction)) {
        if (reqProdInstBlock.getAmount().getValue().compareTo(zeroBigDecimal) == 0) {
          toSleepWithFlag(fetchedProdInstBlock, nowTime, productInstance.getId());
        } else {
          return replaceWithAmount(fetchedProdInstBlock, reqProdInstBlock, productInstance,
              reqProdInstBlock.getAmount().getValue(), nowTime);
        }
      }
    }

    return fetchedProdInstBlock;
  }

  private void closeBlock(ProductInstanceBlocksEntity block, Instant now) {
    block.setEndDate(now);
    block.setStatus(CLOSED.getName());
    block.setChangeDate(now);
  }

  private void toSleepWithFlag(ProductInstanceBlocksEntity block, Instant now, UUID productInstanceId) {
    block.setEndDate(now);
    block.setStatus(BlockingStatus.SLEEP.getName());
    block.setChangeDate(now);
    ProductInstanceFlagsEntity productInstancesFlag = getProdInstFlagWithDecrHasBlock(productInstanceId, false);
    updateBlockWithFlag(block, productInstancesFlag);
  }

  private ProductInstanceBlocksEntity replaceWithAmount(ProductInstanceBlocksEntity current,
                                                        ChangeReqProductInstanceBlockDto req,
                                                        ProductInstanceEntity productInstance,
                                                        BigDecimal newAmount,
                                                        Instant now) {
    closeBlock(current, now);
    ProductInstanceBlocksEntity clonedBlock = cloneActiveProductInstanceBlock(current, req, productInstance, newAmount);
    saveBlocks(clonedBlock);
    updateBlocks(current);
    return clonedBlock;
  }

  public void saveBlocks(ProductInstanceBlocksEntity productInstanceBlocks) {
    jooqProductInstanceBlockRepository.save(productInstanceBlocks);
  }

  public void updateBlocks(ProductInstanceBlocksEntity productInstanceBlocks) {
    jooqProductInstanceBlockRepository.updateById(
        productInstanceBlocks.getId(),
        productInstanceBlocks.getStatus(),
        productInstanceBlocks.getEndDate(),
        productInstanceBlocks.getChangeDate()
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
    return jooqProductInstanceFlagsRepository.findByProduct(prodInstId);
  }

  private void saveBlockAndDecrementFlag(
      ProductInstanceBlocksEntity fetchedProdInstBlock,
      ProductInstanceEntity productInstance,
      BlockingStatus status
  ) {
    ProductInstanceFlagsEntity productInstancesFlag;
    if (isBlockTypeBelongsToParentType(fetchedProdInstBlock.getBlockType().name(), BlockType.ARREST.name())
        || isBlockTypeBelongsToParentType(fetchedProdInstBlock.getBlockType().name(), BlockType.TECHARREST.name())) {
      if (BlockingStatus.SLEEP.equals(status)) {
        updateBlocks(fetchedProdInstBlock);
        return;
      } else {
        productInstancesFlag = getProdInstFlagWithDecrHasBlock(productInstance.getId(), false);
      }
    } else {
      productInstancesFlag = getProdInstFlagWithDecrHasLock(productInstance.getId(), false);
    }
    updateBlockWithFlag(fetchedProdInstBlock, productInstancesFlag);
  }

  private boolean isBlockTypeBelongsToParentType(String blockType, String parentType) {
    return blockType.startsWith(parentType);
  }

  private ProductInstanceFlagsEntity getProdInstFlag(UUID prodInstId, String direction, boolean initNewFlag) {
    ProductInstanceFlagsEntity productInstancesFlag = getFlagByProductInstanceId(prodInstId);
    if (productInstancesFlag == null) {
      log.info("Не найден productInstanceFlag для продукта: {}", prodInstId);
      throw new PpsaBusinessException(E1630);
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
      log.info("Попытка изменить значение поля таблицы флагов на отрицательное! Направление изменения {}", direction);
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
      clonedBlock.setBlockGuid(reqProdInstBlock.getId());
    }
    clonedBlock.setProductInstanceId(productInstance.getId());
    clonedBlock.setStatus(BlockingStatus.ACTIVATED.getName());
    clonedBlock.setStartDate(timeService.getCurrentInstant());
    clonedBlock.setEndDate(null);
    clonedBlock.setChangeDate(timeService.getCurrentInstant());
    clonedBlock.setBlockAmount(blockAmount);
    return clonedBlock;
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void performBlockPostProcessing(UUID productId, String taskId) {
    blockPostProcessing(productId, taskId);
  }

  public void blockPostProcessing(UUID productId, String taskId) {
    calcBalancePostBlockService.postBlockProcessing(productId, taskId, false, false);
    createSubRegister(productId);
    updateAvailableBalance(productId);
  }

  public void incrementEtag(UUID productInstanceId) {
    jooqRegistersRepository.incrementMainRegisterEtag(productInstanceId);
    jooqProductInstanceRepository.incrementProductEtag(productInstanceId);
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

  public BlockingResponseDto getProdInstBlockRespDtoWithHeldAmt(String id,
                                                                String blockId,
                                                                String blockSystem,
                                                                BigDecimal heldAmount, String curr, OffsetDateTime executeDate,
                                                                ProductInstanceAccountDto accountDto) {
    BlockingResponseDto blockingResponseDataDto = new BlockingResponseDto();
    blockingResponseDataDto.setId(id);
    blockingResponseDataDto.setSystem(PPSA);
    blockingResponseDataDto.setExecuteDate(executeDate);
    blockingResponseDataDto.setProductInstanceAccountDto(accountDto);
    ProductInstanceBlockResponseDto productInstanceBlockDto = new ProductInstanceBlockResponseDto();
    productInstanceBlockDto.setId(blockId);
    productInstanceBlockDto.setSystem(blockSystem);
    productInstanceBlockDto.setRestrictedAmount(
        AmountResponseDto.builder()
            .value(heldAmount)
            .currency(curr)
            .build()
    );
    blockingResponseDataDto.setProductInstanceBlock(productInstanceBlockDto);
    return blockingResponseDataDto;
  }

  public ProductInstanceBlocksEntity createAndSaveProdInstBlockCancel(
      ProductInstanceBlocksEntity fetchedProdInstBlock,
      ProductInstanceEntity productInstance
  ) {
    Instant nowTime = timeService.getCurrentInstant();
    if (BlockingStatus.SLEEP.getName().equals(fetchedProdInstBlock.getStatus())) {
      ProductInstanceBlocksEntity clonedBlock = mapper.mapProdInstBlock(fetchedProdInstBlock);
      clonedBlock.setStartDate(nowTime);
      closeBlock(clonedBlock, nowTime);
      closeBlock(fetchedProdInstBlock, nowTime);
      updateBlocks(fetchedProdInstBlock);
      saveBlockAndDecrementFlag(clonedBlock, productInstance, BlockingStatus.SLEEP);
      return clonedBlock;
    } else if (BlockingStatus.ACTIVATED.getName().equals(fetchedProdInstBlock.getStatus())) {
      closeBlock(fetchedProdInstBlock, nowTime);
      saveBlockAndDecrementFlag(fetchedProdInstBlock, productInstance, BlockingStatus.ACTIVATED);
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
    ProductInstanceBlocksEntity productInstanceBlock = getProductInstanceBlockArrestCommon(productInstance, requestProductInstanceBlock);
    productInstanceBlock.setBlockKind(requestProductInstanceBlock.getClassDto());
    return productInstanceBlock;
  }

  public ProductInstanceBlocksEntity createProdInstBlockTechArrest(ProductInstanceEntity productInstance,
                                                                   TechArrestProductInstanceBlockDto requestProductInstanceBlock) {
    return getProductInstanceBlockArrestCommon(productInstance, requestProductInstanceBlock);
  }

  private ProductInstanceBlocksEntity getProductInstanceBlockArrestCommon(
      ProductInstanceEntity productInstance,
      CommonArrestDto requestProductInstanceBlock) {
    ProductInstanceBlocksEntity productInstanceBlock = getProductInstanceBlockCommon(
        productInstance);
    productInstanceBlock.setBlockGuid(requestProductInstanceBlock.getId());
    productInstanceBlock.setSystem(requestProductInstanceBlock.getSystem());
    productInstanceBlock.setK1(requestProductInstanceBlock.getK1());
    productInstanceBlock.setK2(requestProductInstanceBlock.getK2());
    productInstanceBlock.setK3(requestProductInstanceBlock.getK3());
    productInstanceBlock.setBlockType(BlockType.valueOf(requestProductInstanceBlock.getType()));
    productInstanceBlock.setDictCurrencyValue(requestProductInstanceBlock.getAmount().getCurrency());
    productInstanceBlock.setBlockAmount(requestProductInstanceBlock.getAmount().getValue());
    productInstanceBlock.setPriority(requestProductInstanceBlock.getCnt());
    productInstanceBlock.setLwf(requestProductInstanceBlock.getLwf());
    productInstanceBlock.setIgnor229fz(requestProductInstanceBlock.getIgnor229Fz());
    return productInstanceBlock;
  }

  private ProductInstanceBlocksEntity getProductInstanceBlockCommon(ProductInstanceEntity productInstance) {
    ProductInstanceBlocksEntity productInstanceBlock = new ProductInstanceBlocksEntity();
    productInstanceBlock.setId(UUID.randomUUID());
    productInstanceBlock.setEntityVersion(1);
    productInstanceBlock.setProductInstanceId(productInstance.getId());
    productInstanceBlock.setStatus(BlockingStatus.ACTIVATED.getName());
    productInstanceBlock.setDictCurrencyValue(RUB);
    productInstanceBlock.setStartDate(timeService.getCurrentInstant());
    productInstanceBlock.setChangeDate(timeService.getCurrentInstant());
    productInstanceBlock.setFirstBlock(timeService.getCurrentInstant());
    return productInstanceBlock;
  }

  private ProductInstanceBlocksEntity createProdInstBlockSuspensionCourtBankrupt(ProductInstanceEntity productInstance,
                                                                                 SuspensionCourtBankruptProdInstBlockDto prodInstBlockDto) {
    ProductInstanceBlocksEntity productInstanceBlock =
        getProductInstanceBlockCommon(productInstance);
    productInstanceBlock.setBlockGuid(prodInstBlockDto.getId());
    productInstanceBlock.setSystem(prodInstBlockDto.getSystem());
    productInstanceBlock.setBlockType(BlockType.valueOf(prodInstBlockDto.getType()));
    return productInstanceBlock;
  }

  private BigDecimal getHeldAmount(UUID prodInstId, String blockId) {
    try {
      return calcBalanceHeldAmountService.calcHeldAmountFactArrestSum(prodInstId, blockId);
    } catch (Exception ex) {
      throw new FasException(E914);
    }
  }
}
