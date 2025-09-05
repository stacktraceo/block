package ru.vtb.rtls.ppsa.block.service.api.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.vtb.ppsa.block.ProductInstanceBlockType;
import ru.vtb.ppsa.block.model.dto.base.AccountDto;
import ru.vtb.ppsa.block.model.dto.base.BlockingStatus;
import ru.vtb.ppsa.block.model.dto.base.CurDictIdType;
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
import ru.vtb.rtls.ppsa.block.service.api.service.validator.BlockingRequestValidator;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceBlocksEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceFlagsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegistersEntity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static ru.vtb.ppsa.block.model.dto.base.BlockingStatus.CLOSED;
import static ru.vtb.ppsa.block.model.dto.base.BlockingStatus.SLEEP;
import static ru.vtb.ppsa.block.model.dto.base.OperationDirectionDto.DEC;
import static ru.vtb.ppsa.block.model.dto.base.OperationDirectionDto.INC;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E2112;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E800;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E903;
import static ru.vtb.rtls.ppsa.block.service.api.metric.BlockMetricNames.CREATE_TECH_ARREST;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constants.ProductTypes.PRODUCT_TYPE_NS;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constants.ProductTypes.PRODUCT_TYPE_OMS;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constants.ProductTypes.PRODUCT_TYPE_VKL;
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
  private static final String CREATE_SUSPENSION_COURT_BANKRUPT = "[createSuspensionCourtBankrupt]";

  private final BlockingRequestValidator blockingRequestValidator;
  private final JooqProductInstanceBlockRepository jooqProductInstanceBlockRepository;
  private final JooqRegistersRepository jooqRegistersRepository;
  private final JooqProductInstanceBlockFlagsRepository jooqProductInstanceFlagsRepository;
  private final BlockingEventMapper mapper;
  private final TimeService timeService;

  @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = RuntimeException.class)
  public BlockingResultsDto<BlockingResponseDto> createArrest(ArrestRequestDto createArrestReqData,
                                                              ProductInstanceEntity productInstance) {
    ArrestRequestDataDto data = createArrestReqData.getData();
    if (data.getProductInstanceBlock().getAmount().getValue().compareTo(BigDecimal.valueOf(0)) < 0
        || data.getProductInstanceBlock().getLwf()) {
      throw new BusinessServiceException(E800);
    }
    UUID prodInstId = UUID.fromString(data.getId());
    blockingRequestValidator.validateArrest(createArrestReqData, productInstance);
    ArrestProductInstanceBlockDto requestProductInstanceBlock = data.getProductInstanceBlock();
    ProductInstanceBlocksEntity productInstanceBlock = createProdInstBlockArrest(productInstance, requestProductInstanceBlock);
    //TODO ProductInstancesFlag тут идет создание, нужно ли нам
    saveBlock(productInstanceBlock);
    ProductInstanceAccountDto productInstanceAccountDto = getProdInstAccount(prodInstId);
    //TODO что за метод
    // BigDecimal heldAmount = getHeldAmount(prodInstId, requestProductInstanceBlock.getId());
    //TODO что за апдейт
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
      throw new BusinessServiceException(E800);
    }
    UUID prodInstId = UUID.fromString(data.getId());
    blockingRequestValidator.validateTechArrest(createTechArrestReqData, productInstance);
    TechArrestProductInstanceBlockDto requestProductInstanceBlock = data.getProductInstanceBlock();
    ProductInstanceBlocksEntity productInstanceBlock = createProdInstBlockTechArrest(productInstance, requestProductInstanceBlock);
    //TODO ProductInstancesFlag тут идет создание, нужно ли нам
    saveBlock(productInstanceBlock);
    ProductInstanceAccountDto productInstanceAccountDto = getProdInstAccount(prodInstId);
    //TODO что за метод
    // BigDecimal heldAmount = getHeldAmount(prodInstId, requestProductInstanceBlock.getId());
    //TODO что за апдейт
    OffsetDateTime executeDate = timeService.toOffsetDateTime(productInstanceBlock.getStartDate());
    return new BlockingResultsDto<>(productInstance,
        getProdInstBlockRespDto(
            data,
            executeDate,
            productInstanceAccountDto));
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = FasException.class)
  public BlockingResultsDto<BlockingResponseDto> change(ChangeReqDto requestData,
                                                        ProductInstanceEntity productInstance) {
    ChangeReqDataDto data = requestData.getData();
    UUID prodInstId = UUID.fromString(data.getId());
    ChangeReqProductInstanceBlockDto productInstanceBlock = data.getProductInstanceBlock();
    if (productInstanceBlock.getAmount().getValue().compareTo(BigDecimal.valueOf(0)) < 0) {
      throw new BusinessServiceException(E800);
    }
    ProductInstanceBlocksEntity productInstanceBlockGet = blockingRequestValidator.validateChangeRequest(requestData, productInstance);
    ProductInstanceBlocksEntity savedBlock = createAndSaveProdInstBlockChange(
        productInstance, productInstanceBlock, productInstanceBlockGet);
    OffsetDateTime executeDate = timeService.toOffsetDateTime(savedBlock.getStartDate());
    ProductInstanceAccountDto respAccountDto = getProdInstAccount(prodInstId);

    return new BlockingResultsDto<>(productInstance, getProdInstBlockRespDto(data, executeDate, respAccountDto));
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = FasException.class)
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

  @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = FasException.class)
  public BlockingResultsDto<BlockingResponseDto> suspensionCourtBankruptRequest(
      SuspensionCourtBankruptDto requestData,
      ProductInstanceEntity productInstance,
      List<ProductInstanceBlockType> productInstanceBlockTypes) {

    SuspensionCourtBankruptDataDto data = requestData.getData();
    UUID prodInstId = UUID.fromString(data.getId());
    blockingRequestValidator.validateSuspension(requestData, productInstanceBlockTypes);
    SuspensionCourtBankruptProdInstBlockDto requestProductInstanceBlock = data.getProductInstanceBlock();
    ProductInstanceBlocksEntity productInstanceBlock = createProdInstBlockSuspensionCourtBankrupt(productInstance,
        requestProductInstanceBlock);
    //TODO ProductInstancesFlag тут идет создание, нужно ли нам
    saveBlock(productInstanceBlock);
    ProductInstanceAccountDto respAccountDto = getProdInstAccount(prodInstId);
    OffsetDateTime executeDate = timeService.toOffsetDateTime(productInstanceBlock.getStartDate());
    return new BlockingResultsDto<>(productInstance,
        getProdInstBlockRespDto(
            data,
            executeDate,
            respAccountDto));
  }

  public ProductInstanceBlocksEntity createAndSaveProdInstBlockChange(ProductInstanceEntity productInstance,
                                                                      ChangeReqProductInstanceBlockDto reqProdInstBlock,
                                                                      ProductInstanceBlocksEntity fetchedProdInstBlock) {
    BigDecimal zeroBigDecimal = BigDecimal.ZERO;

    //Sleep+increase/empty+amount>0
    if (SLEEP.getName().equals(fetchedProdInstBlock.getStatus())) {
      ProductInstanceBlocksEntity clonedBlock =
          cloneActiveProductInstanceBlock(
              fetchedProdInstBlock, null, productInstance,
              //TODO
              new BigDecimal(0)
          );

      //TODO сделать отправку в productInstancesFlag
      jooqProductInstanceBlockRepository.save(clonedBlock);
      return clonedBlock;

    } else if (BlockingStatus.ACTIVATED.getName().equals(fetchedProdInstBlock.getStatus())) {
      BigDecimal blockAmount = fetchedProdInstBlock.getBlockAmount();

      // Activated+decrease+amount>0
      if (DEC.getFullName().equalsIgnoreCase(reqProdInstBlock.getDirection())) {
        blockAmount = blockAmount.subtract(reqProdInstBlock.getAmount().getValue());

        if (blockAmount.compareTo(zeroBigDecimal) <= 0) {
          fetchedProdInstBlock.setEndDate(timeService.getCurrentInstant());
          fetchedProdInstBlock.setStatus(SLEEP.getName());
          //TODO сделать отправку в productInstancesFlag
          updateBlocks(fetchedProdInstBlock);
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
      } else if (reqProdInstBlock.getDirection() == null) {
        if (reqProdInstBlock.getAmount().getValue().compareTo(zeroBigDecimal) == 0) {
          fetchedProdInstBlock.setEndDate(timeService.getCurrentInstant());
          fetchedProdInstBlock.setStatus(SLEEP.getName());
          //TODO сделать отправку в productInstancesFlag
          updateBlocks(fetchedProdInstBlock);
          //Activated+empty+amount>0
        } else {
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

  private ProductInstanceFlagsEntity getProdInstFlag(UUID prodInstId, String direction, boolean initNewFlag) {
    ProductInstanceFlagsEntity productInstancesFlag = getFlagByProductInstanceId(prodInstId);
    if (productInstancesFlag == null) {
      if (initNewFlag && INCR_HAS_BLOCK.equals(direction)) {
        // productInstanceFlagService.initByProductInstanceIdAndBlockType(prodInstId, BlockType.BLOCK);
      } else if (initNewFlag && INCR_HAS_LOCK.equals(direction)) {
        //productInstanceFlagService.initByProductInstanceIdAndBlockType(prodInstId, BlockType.LOCK));
      } else {
        log.error("Не найден productInstanceFlag для продукта: {}", prodInstId);
        throw new BusinessServiceException(E2112);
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
    String currencyDictId = getCurrencyDictId(productInstance.getProductInstanceNumber(), CHANGE, productInstance.getId());
    clonedBlock.setDictCurrencyValue(currencyDictId);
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
    if (jooqProductInstanceBlockRepository.findById(productInstanceBlock.getId()).isPresent()) {
      throw new BusinessServiceException(E903, productInstanceBlock.getId());
    }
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
    //Status Sleep
    if (SLEEP.getName().equals(fetchedProdInstBlock.getStatus())) {
      ProductInstanceBlocksEntity clonedBlock = mapper.mapProdInstBlock(fetchedProdInstBlock);
      clonedBlock.setProductInstanceId(productInstance.getId());
      clonedBlock.setStatus(CLOSED.getName());
      clonedBlock.setStartDate(timeService.getCurrentInstant());
      clonedBlock.setEndDate(timeService.getCurrentInstant());
      //TODO productInstance.getClassId() в 2193 нужно корректно поставить для 2194
      String currencyDictId = getCurrencyDictId(productInstance.getProductInstanceNumber(), CANCEL, productInstance.getId());
      clonedBlock.setDictCurrencyValue(currencyDictId);

      jooqProductInstanceBlockRepository.save(clonedBlock); //TODO переделать когда появится flag
      return clonedBlock;
      //Status Activated
    } else if (BlockingStatus.ACTIVATED.getName().equals(fetchedProdInstBlock.getStatus())) {
      fetchedProdInstBlock.setEndDate(timeService.getCurrentInstant());
      fetchedProdInstBlock.setStatus(CLOSED.getName());
      updateBlocks(fetchedProdInstBlock);
      //TODO переделать когда появится flag
    }
    return fetchedProdInstBlock;
  }

  public ProductInstanceAccountDto getProdInstAccount(UUID productInstanceId) {
    RegistersEntity register = jooqRegistersRepository.findByProductInstanceIdAndIsMainIsTrueAndEndDateIsNull(productInstanceId);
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

  public String getCurrencyDictId(String productClass, String methodName, UUID productId) {
    if (PRODUCT_TYPE_NS.equals(productClass) || PRODUCT_TYPE_VKL.equals(productClass)) {
      return CurDictIdType.OKV.name();
    } else if (PRODUCT_TYPE_OMS.equals(productClass)) {
      return CurDictIdType.KKV.name();
    } else {
      log.error("Для ЭП отсутствует класс, метод {}, ID ЭП {}, class_id {}", methodName, productId, productClass);
      return null;
    }
  }

  private ProductInstanceBlocksEntity getProductInstanceBlockCommon(ProductInstanceEntity productInstance,
                                                                    String methodName) {
    ProductInstanceBlocksEntity productInstanceBlock = new ProductInstanceBlocksEntity();
    productInstanceBlock.setProductInstanceId(productInstance.getId());
    productInstanceBlock.setStatus(BlockingStatus.ACTIVATED.getName());
    //TODO productInstance.getClassId() в 2193 нужно корректно поставить для 2194
    String currencyDictId = getCurrencyDictId(productInstance.getProductInstanceNumber(), methodName, productInstance.getId());
    productInstanceBlock.setDictCurrencyValue(currencyDictId);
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
