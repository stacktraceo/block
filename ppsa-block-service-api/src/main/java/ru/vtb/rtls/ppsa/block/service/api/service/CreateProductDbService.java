package ru.vtb.rtls.ppsa.block.service.api.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.vtb.ppsa.block.model.dto.base.AccountDto;
import ru.vtb.ppsa.block.model.dto.base.BlockingStatus;
import ru.vtb.ppsa.block.model.dto.blocking.request.db.CreateDbRequestDataDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.db.ProductInstanceDbBlockRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.ProductInstanceAccountDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.ProductInstanceBlockResponseDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.db.CreateDbResponseDto;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;
import ru.vtb.rtls.ppsa.block.service.api.dto.BlockingResultsDto;
import ru.vtb.rtls.ppsa.block.service.api.exception.BusinessServiceException;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockFlagsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqRegistersRepository;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceBlocksEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceFlagsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegistersEntity;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E901;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E903;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E917;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constants.CurrencyCodes.RUB;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constants.Systems.ASAF;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constants.Systems.PPSA;

@Slf4j
@Service
@RequiredArgsConstructor
public class CreateProductDbService {
  private static final String DB_FULL_CODE = "DB_FULL";
  private static final String DB_CLIENT_CODE = "DB_CLIENT";
  private static final String METHOD_NAME = "[createDb]";
  private static final List<String> VALID_BLOCK_TYPES = List.of(DB_FULL_CODE, DB_CLIENT_CODE);
  private final JooqProductInstanceBlockRepository productInstanceBlockRepository;
  private final JooqRegistersRepository registersRepository;
  private final JooqProductInstanceBlockFlagsRepository flagsRepository;
  private final TimeService timeService;

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  @Retryable(include = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public BlockingResultsDto<CreateDbResponseDto> createDb(CreateDbRequestDataDto requestDto, ProductInstanceEntity productInstance) {
    String blockType = requestDto.getProductInstanceBlock().getType();
    UUID productInstanceId = UUID.fromString(requestDto.getId());

    validateCreateDb(requestDto);

    //5 Ищем блокировку другого типа (ищем и закрываем DB_CLIENT если пришла DB_FULL. И наоборот)
    String blockTypeToClose = getBlockTypeToClose(blockType);

    List<ProductInstanceBlocksEntity> existingDbClientBlocksList =
        productInstanceBlockRepository.findAllByProductInstanceIdAndBlockTypeAndStatus(productInstanceId,
            blockTypeToClose, BlockingStatus.ACTIVATED.getName());

    //5.1 Закрываем блокировку если нашли
    boolean isAnyBlockClosed = false;
    if (!existingDbClientBlocksList.isEmpty()) {
      isAnyBlockClosed = true;
      for (ProductInstanceBlocksEntity productInstanceBlock : existingDbClientBlocksList) {
        Instant now = timeService.getCurrentInstant();
        log.debug("Метод {} - закрытие блокировки в product_instance_blocks с id = {}, типом = {}, новым end_date = {}",
            METHOD_NAME, productInstanceBlock.getId(), blockTypeToClose, now);
        productInstanceBlockRepository.updateById(productInstanceBlock.getId(), "Closed", now);
      }
    }

    //5.2 Создаём новую блокировку
    log.debug("Метод {} - создание блокировки в product_instance_blocks с для productInstanceId = {} с типом = {} ",
        METHOD_NAME, productInstanceId, blockType);
    ProductInstanceBlocksEntity createdInstanceBlock = productInstanceBlockRepository.save(getProductInstanceBlock(requestDto,
        productInstance, blockType));

    //TODO 6 Поиск основного регистра
    RegistersEntity register = registersRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(productInstanceId, true);

    if (!isAnyBlockClosed) {
      incrementLockCounterOrInitializeFlags(productInstanceId);
    }

    OffsetDateTime executeDate = timeService.toOffsetDateTime(createdInstanceBlock.getStartDate());
    return new BlockingResultsDto<>(productInstance, createResponse(productInstanceId, register.getId(),
        createdInstanceBlock.getBlockGuid(), register.getAccGlobalId(), executeDate));
  }

  private void incrementLockCounterOrInitializeFlags(UUID productInstanceId) {
    ProductInstanceFlagsEntity productInstanceFlag = flagsRepository.getByProductInstanceId(productInstanceId);
    if (productInstanceFlag == null) {
      log.error("Не найден productInstanceFlag для продукта: {}", productInstanceId);
      //TODO Добавить ошибку когда будет либа расчета new ErrorCode(2112, "229F, не задан обязательный параметр %s");
    } else {
      log.debug("Метод {} - увеличение счетчика приостановлений (has_lock) в pprs_product_instances_flags "
              + "для productInstanceId = {} с типом = {} ", METHOD_NAME, productInstanceId, "LOCK");
      flagsRepository.incrementHasLockById(productInstanceFlag.getId());
    }
  }

  private void validateCreateDb(CreateDbRequestDataDto requestDto) {
    log.info("## Валидация DB");

    ProductInstanceDbBlockRequestDto blockReq = requestDto.getProductInstanceBlock();

    if (!VALID_BLOCK_TYPES.contains(blockReq.getType())) {
      throw new BusinessServiceException(E901);
    }

    UUID productInstanceId = UUID.fromString(requestDto.getId());
    UUID blockGuid = UUID.fromString(blockReq.getId());

    checkForExistingBlock(productInstanceId, blockReq.getType());

    if (productInstanceBlockRepository.existsByBlockGuid(blockGuid)) {
      throw new BusinessServiceException(E903);
    }
    log.info("## Валидация DB окончена");
  }

  private void checkForExistingBlock(UUID productInstanceId, String blockType) {
    boolean isExistingBlockFound = productInstanceBlockRepository.existsByProductInstanceIdAndBlockTypeAndStatus(
        productInstanceId, blockType, BlockingStatus.ACTIVATED.getName());
    if (isExistingBlockFound) {
      throw new BusinessServiceException(E917);
    }
  }

  private String getBlockTypeToClose(String newBlockType) {
    return DB_FULL_CODE.equals(newBlockType) ? DB_CLIENT_CODE : DB_FULL_CODE;
  }

  private ProductInstanceBlocksEntity getProductInstanceBlock(CreateDbRequestDataDto requestDto,
                                                              ProductInstanceEntity productInstanceId,
                                                              String blockType) {
    ProductInstanceDbBlockRequestDto productInstanceBlock = requestDto.getProductInstanceBlock();
    UUID blockGuid = UUID.fromString(productInstanceBlock.getId());
    return new ProductInstanceBlocksEntity()
        .setProductInstanceId(productInstanceId.getId())
        .setBlockGuid(blockGuid)
        .setBlockType(blockType)
        .setStatus(BlockingStatus.ACTIVATED.getName())
        .setStartDate(timeService.getCurrentInstant())
        .setSystem(productInstanceBlock.getSystem())
        .setFirstBlock(timeService.getCurrentInstant())
        .setDictCurrencyValue(RUB);
  }

  private CreateDbResponseDto createResponse(UUID productInstanceId,
                                            UUID registerId,
                                            UUID blockGuidId,
                                            UUID registerAccGlobalId,
                                            OffsetDateTime executeDate) {
    AccountDto account = new AccountDto();
    account.setId(registerAccGlobalId.toString());
    account.setSystem(PPSA);

    ProductInstanceAccountDto productInstanceAccount = new ProductInstanceAccountDto();
    productInstanceAccount.setId(registerId != null ? registerId.toString() : null);
    productInstanceAccount.setSystem(PPSA);
    productInstanceAccount.setAccountDto(account);

    ProductInstanceBlockResponseDto productInstanceBlockResponseDto = new ProductInstanceBlockResponseDto();
    productInstanceBlockResponseDto.setId(blockGuidId != null ? blockGuidId.toString() : null);
    productInstanceBlockResponseDto.setSystem(ASAF);

    return CreateDbResponseDto.builder()
        .id(productInstanceId.toString())
        .system(PPSA)
        .executeDate(executeDate)
        .productInstanceAccount(productInstanceAccount)
        .productInstanceBlock(productInstanceBlockResponseDto)
        .build();
  }
}
