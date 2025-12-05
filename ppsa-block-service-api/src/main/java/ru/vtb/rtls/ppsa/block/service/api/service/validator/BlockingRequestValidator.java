package ru.vtb.rtls.ppsa.block.service.api.service.validator;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;
import ru.vtb.ppsa.block.ProductInstanceBlockType;
import ru.vtb.ppsa.block.model.dto.blocking.request.arrest.ArrestProductInstanceBlockDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.arrest.ArrestRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.cancel.CancelRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.change.ChangeReqDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.change.ChangeReqProductInstanceBlockDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.common.CommonArrestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.common.CommonProductInstanceBlockDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.suspension.SuspensionCourtBankruptDataDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.suspension.SuspensionCourtBankruptDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.suspension.SuspensionCourtBankruptProdInstBlockDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.techarrest.TechArrestProductInstanceBlockDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.techarrest.TechArrestRequestDto;
import ru.vtb.rtls.ppsa.api.generator.exception.PpsaBusinessException;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockRepository;
import ru.vtb.rtls.ppsa.dictionary.model.generated.jooq.tables.pojos.Dict097Tbl1Entity;
import ru.vtb.rtls.ppsa.dictionary.model.repository.dict.Dict097Tbl1Repository;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceBlocksEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import static ru.vtb.ppsa.block.ProductInstanceBlockType.ARREST_FNS_00;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.ARREST_FNS_01;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.ARREST_FTS;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.ARREST_ID;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.ARREST_ID_ARBTR;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_DEP_FNS_2;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_DEP_FNS_3;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_DEP_FNS_4;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_FNS_2;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_FNS_3;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_FNS_4;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_ID_1;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_ID_2;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_ID_3;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_ID_4;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_ID_5;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_ID_ARBTR_1;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_ID_ARBTR_2;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_ID_ARBTR_3;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_ID_ARBTR_4;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.TECHARREST_ID_ARBTR_5;
import static ru.vtb.ppsa.block.model.dto.base.BlockingStatus.ACTIVATED;
import static ru.vtb.ppsa.block.model.dto.base.BlockingStatus.CLOSED;
import static ru.vtb.ppsa.block.model.dto.base.BlockingStatus.SLEEP;
import static ru.vtb.ppsa.block.model.dto.base.OperationDirectionDto.DEC;
import static ru.vtb.ppsa.block.model.dto.base.OperationDirectionDto.INC;
import static ru.vtb.ppsa.block.model.dto.base.OperationDirectionDto.UPDATE;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E404;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E415;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E800;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E901;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E902;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E903;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E904;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E905;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E906;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E909;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E912;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E916;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E917;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constants.BlockingConstants.TECHARREST_FNS;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constants.CurrencyCodes.RUB;

@Slf4j
@Service
@RequiredArgsConstructor
public class BlockingRequestValidator {

  private static final List<ProductInstanceBlockType> ARREST_VALID_BLOCK_TYPES = List.of(ARREST_ID, ARREST_ID_ARBTR, ARREST_FNS_00,
      ARREST_FNS_01, ARREST_FTS);
  private static final List<ProductInstanceBlockType> TECH_ARREST_VALID_BLOCK_TYPES = List.of(TECHARREST_FNS_2,
          TECHARREST_FNS_3, TECHARREST_FNS_4, TECHARREST_DEP_FNS_2, TECHARREST_DEP_FNS_3, TECHARREST_DEP_FNS_4, TECHARREST_ID_1,
          TECHARREST_ID_2, TECHARREST_ID_3, TECHARREST_ID_4, TECHARREST_ID_5, TECHARREST_ID_ARBTR_1, TECHARREST_ID_ARBTR_2,
      TECHARREST_ID_ARBTR_3, TECHARREST_ID_ARBTR_4, TECHARREST_ID_ARBTR_5);

  private final JooqProductInstanceBlockRepository productInstanceBlockRepository;
  private final Dict097Tbl1Repository dict097Tbl1Repository;

  public void validateArrest(ArrestRequestDto createTechArrestReqData, ProductInstanceEntity productInstance) {
    log.info("## Валидация Arrest");
    ArrestProductInstanceBlockDto productInstanceBlock = createTechArrestReqData.getData().getProductInstanceBlock();
    validateArrestCommon(productInstanceBlock, productInstance, ARREST_VALID_BLOCK_TYPES);
    BigDecimal amountValue = productInstanceBlock.getAmount().getValue();
    validateAmountNotNegative(amountValue);
    checkAmountValueEqZero(amountValue);
    checkArrestClass(productInstanceBlock);
    log.info("## Валидация Arrest окончена");
  }

  public void validateTechArrest(TechArrestRequestDto requestData, ProductInstanceEntity productInstance) {
    log.info("## Валидация TechArrest");
    TechArrestProductInstanceBlockDto productInstanceBlock = requestData.getData().getProductInstanceBlock();
    validateArrestCommon(productInstanceBlock, productInstance, TECH_ARREST_VALID_BLOCK_TYPES);
    String blockType = productInstanceBlock.getType();
    BigDecimal amountValue = productInstanceBlock.getAmount().getValue();
    validateAmountNotNegative(amountValue);
    checkAmountValueGreaterThanZero(blockType, amountValue);
    log.info("## Валидация TechArrest окончена");
  }

  public ProductInstanceBlocksEntity validateCancelRequest(CancelRequestDto requestData) {
    log.info("## Валидация отмены блокировки/ареста");
    CommonProductInstanceBlockDto productInstanceBlock = requestData.getData().getProductInstanceBlock();
    log.info("## Валидация отмены блокировки/ареста окончена");
    return validateExistingProdInstBlock(productInstanceBlock.getId(), requestData.getData().getId());
  }

  public void validateSuspension(SuspensionCourtBankruptDto requestData, List<ProductInstanceBlockType> validBlockTypes) {
    log.info("## Валидация Suspension");
    SuspensionCourtBankruptDataDto data = requestData.getData();
    String type = data.getProductInstanceBlock().getType();
    SuspensionCourtBankruptProdInstBlockDto productInstanceBlock = data.getProductInstanceBlock();
    checkType(productInstanceBlock.getType(), validBlockTypes);
    checkNotExistingProdInstBlock(productInstanceBlock.getId());
    checkNotExistingSuspensionBankrupt(UUID.fromString(data.getId()), type);
    log.info("## Валидация Suspension окончена");
  }

  public void validateCourt(SuspensionCourtBankruptDto requestData, List<ProductInstanceBlockType> validBlockTypes) {
    log.info("## Валидация Court");
    SuspensionCourtBankruptDataDto data = requestData.getData();
    SuspensionCourtBankruptProdInstBlockDto productInstanceBlock = data.getProductInstanceBlock();
    checkType(productInstanceBlock.getType(), validBlockTypes);
    checkNotExistingProdInstBlock(productInstanceBlock.getId());
    log.info("## Валидация Court окончена");
  }

  public void validateBankrupt(SuspensionCourtBankruptDto requestData, List<ProductInstanceBlockType> validBlockTypes) {
    log.info("## Валидация Bankrupt");
    SuspensionCourtBankruptDataDto data = requestData.getData();
    String type = data.getProductInstanceBlock().getType();
    SuspensionCourtBankruptProdInstBlockDto productInstanceBlock = data.getProductInstanceBlock();
    checkType(productInstanceBlock.getType(), validBlockTypes);
    checkNotExistingProdInstBlock(productInstanceBlock.getId());
    checkNotExistingSuspensionBankrupt(UUID.fromString(data.getId()), type);
    log.info("## Валидация Bankrupt окончена");
  }

  private void checkNotExistingSuspensionBankrupt(UUID productInstanceId, String blockType) {
    if (productInstanceBlockRepository.existsByProductInstanceIdAndBlockTypeAndStatus(productInstanceId,
            blockType, ACTIVATED.getName())) {
      throw new PpsaBusinessException(E917);
    }
  }

  private void checkAmountValueGreaterThanZero(String blockType, BigDecimal amountValue) {
    if (blockTypeIsNotOneOf(blockType, TECHARREST_FNS) && equalsToZero(amountValue)) {
      throw new PpsaBusinessException(E905);
    }
  }

  private boolean blockTypeIsNotOneOf(String blockType, Set<ProductInstanceBlockType> types) {
    return types.stream().noneMatch(type -> type.name().equalsIgnoreCase(blockType));
  }

  public ProductInstanceBlocksEntity validateChangeRequest(ChangeReqDto requestData, ProductInstanceEntity productInstance) {
    log.info("## Валидация изменения блокировки/ареста");
    ChangeReqProductInstanceBlockDto reqProdInstBlock = requestData.getData().getProductInstanceBlock();
    validateAmountNotNegative(reqProdInstBlock.getAmount().getValue());
    checkDirection(reqProdInstBlock.getDirection());
    checkDictCurrency(reqProdInstBlock.getAmount().getCurrency(), RUB);
    ProductInstanceBlocksEntity fetchedProdInstBlock = validateExistingProdInstBlockChangeReq(
            reqProdInstBlock.getId(),
            requestData.getData().getId());
    if (SLEEP.getName().equals(fetchedProdInstBlock.getStatus())) {
      if (DEC.getFullName().equalsIgnoreCase(reqProdInstBlock.getDirection())
              || (reqProdInstBlock.getDirection() == null && equalsToZero(reqProdInstBlock.getAmount().getValue()))) {
        throw new PpsaBusinessException(E912);
      }
      if (INC.getFullName().equalsIgnoreCase(reqProdInstBlock.getDirection())) {
        checkAmountValueEqZero(reqProdInstBlock.getAmount().getValue());
      }
    }
    if (ACTIVATED.getName().equals(fetchedProdInstBlock.getStatus())) {
      if (reqProdInstBlock.getDirection() == null
                && reqProdInstBlock.getAmount().getValue().compareTo(fetchedProdInstBlock.getBlockAmount()) == 0) {
        throw new PpsaBusinessException(E906);
      }
    }
    log.info("## Валидация изменения блокировки/ареста окончена");
    return fetchedProdInstBlock;
  }

  private void checkDirection(String direction) {
    if (direction != null && !Set.of(DEC.getFullName(), INC.getFullName(), UPDATE.getFullName())
        .contains(direction.toLowerCase(Locale.ROOT))) {
      throw new PpsaBusinessException(E415);
    }
  }

  private void checkDictCurrency(String currency, String dictCurrencyCode) {
    if (!dictCurrencyCode.equalsIgnoreCase(currency)) {
      throw new PpsaBusinessException(E800.getDesc() + ", валюта не в рублях", E800.getCode());
    }
  }

  private ProductInstanceBlocksEntity validateExistingProdInstBlockChangeReq(String id, String productId) {
    return validateExistingProdInstBlock(id, productId);
  }

  private void validateArrestCommon(CommonArrestDto productInstanceBlock, ProductInstanceEntity productInstance,
                                    List<ProductInstanceBlockType> validBlockTypes) {
    checkType(productInstanceBlock.getType(), validBlockTypes);
    checkIgnor229Fz(productInstanceBlock);
    checkNotExistingProdInstBlock(productInstanceBlock.getId());
  }

  private void checkType(String requestBlockType, List<ProductInstanceBlockType> validBlockTypes) {
    List<Dict097Tbl1Entity> values = dict097Tbl1Repository.findEntitiesByValues(Set.of(requestBlockType));
    boolean isExcludeBlockType = validBlockTypes.stream().noneMatch(blockType -> blockType.name().equalsIgnoreCase(requestBlockType));
    if (CollectionUtils.isEmpty(values) || isExcludeBlockType) {
      throw new PpsaBusinessException(E901);
    }
  }

  private void checkNotExistingProdInstBlock(String blockGuid) {
    if (productInstanceBlockRepository.existsByBlockGuid((blockGuid))) {
      throw new PpsaBusinessException(E903);
    }
  }

  private void checkAmountValueEqZero(BigDecimal amountValue) {
    if (equalsToZero(amountValue)) {
      throw new PpsaBusinessException(E800.getDesc() + ", поле Amount = 0", E800.getCode());
    }
  }

  private static void checkArrestClass(ArrestProductInstanceBlockDto productInstanceBlock) {
    if (!Set.of("criminal", "administrative").contains(productInstanceBlock.getClassDto().toLowerCase(Locale.ROOT))) {
      throw new PpsaBusinessException(E902);
    }
  }

  private boolean equalsToZero(BigDecimal value) {
    return value.compareTo(BigDecimal.ZERO) == 0;
  }

  private void checkIgnor229Fz(CommonArrestDto productInstanceBlock) {
    if (Boolean.FALSE.equals(productInstanceBlock.getIgnor229Fz())) {
      StringBuilder emptyTag = new StringBuilder();

      if (productInstanceBlock.getLwf() == null) {
        emptyTag.append(" lwf");
      }
      if (productInstanceBlock.getK1() == null) {
        emptyTag.append(" k1");
      }
      if (productInstanceBlock.getK2() == null) {
        emptyTag.append(" k2");
      }
      if (productInstanceBlock.getK3() == null) {
        emptyTag.append(" k3");
      }
      if (!emptyTag.isEmpty()) {
        throw new PpsaBusinessException(E404, emptyTag.toString());
      }
    }
  }

  private ProductInstanceBlocksEntity validateExistingProdInstBlock(String blockId, String productId) {
    List<ProductInstanceBlocksEntity> blocks = productInstanceBlockRepository.findByBlockGuid(blockId);

    if (blocks.isEmpty()) {
      throw new PpsaBusinessException(E904);
    }

    ProductInstanceBlocksEntity blockWithMaxStartDate =
            blocks.stream().max(Comparator.comparing(ProductInstanceBlocksEntity::getStartDate)).get();

    long countOfBlocksWithMaxStartDate = blocks.stream()
            .filter(block -> block.getStartDate().equals(blockWithMaxStartDate.getStartDate()))
            .count();
    if (countOfBlocksWithMaxStartDate > 1) {
      throw new PpsaBusinessException(E909);
    }

    if (CLOSED.getName().equals(blockWithMaxStartDate.getStatus())) {
      throw new PpsaBusinessException(E905);
    }

    UUID blockProdInstId = blockWithMaxStartDate.getProductInstanceId();
    if (!Objects.equals(blockProdInstId.toString(), productId)) {
      throw new PpsaBusinessException(E916, " " + blockProdInstId);
    }

    return blockWithMaxStartDate;
  }

  private void validateAmountNotNegative(BigDecimal amountValue) {
    if (amountValue.compareTo(BigDecimal.ZERO) < 0) {
      throw new PpsaBusinessException(E800.getDesc() + ", поле Amount меньше 0", E800.getCode());
    }
  }

}
