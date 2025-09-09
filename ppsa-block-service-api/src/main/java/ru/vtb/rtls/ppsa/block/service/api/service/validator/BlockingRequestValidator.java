package ru.vtb.rtls.ppsa.block.service.api.service.validator;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.vtb.ppsa.block.ProductInstanceBlockType;
import ru.vtb.ppsa.block.model.dto.blocking.request.arrest.ArrestProductInstanceBlockDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.arrest.ArrestRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.cancel.CancelRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.change.ChangeReqDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.change.ChangeReqProductInstanceBlockDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.common.AmountDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.common.CommonArrestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.common.CommonProductInstanceBlockDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.suspension.SuspensionCourtBankruptDataDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.suspension.SuspensionCourtBankruptDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.suspension.SuspensionCourtBankruptProdInstBlockDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.techarrest.TechArrestProductInstanceBlockDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.techarrest.TechArrestRequestDto;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;
import ru.vtb.rtls.ppsa.block.service.api.exception.BusinessServiceException;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockRepository;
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
import static ru.vtb.ppsa.block.ProductInstanceBlockType.BANKRUPT;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.SUSPENSION_DEATH;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.SUSPENSION_FNS_00;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.SUSPENSION_FNS_02;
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
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E404;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E415;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E800;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E901;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E902;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E903;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E904;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E905;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E906;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E909;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E912;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E915;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E916;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E917;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E925;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constants.BlockingConstants.TECHARREST_FNS;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constants.ProductTypes.PRODUCT_TYPE_NS;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constants.ProductTypes.PRODUCT_TYPE_VKL;

@Service
@RequiredArgsConstructor
public class BlockingRequestValidator {

  private static final List<ProductInstanceBlockType> ARREST_VALID_BLOCK_TYPES = List.of(ARREST_ID, ARREST_ID_ARBTR, ARREST_FNS_00,
      ARREST_FNS_01, ARREST_FTS);
  private static final List<ProductInstanceBlockType> TECH_ARREST_VALID_BLOCK_TYPES = List.of(TECHARREST_FNS_2,
          TECHARREST_FNS_3, TECHARREST_FNS_4, TECHARREST_DEP_FNS_2, TECHARREST_DEP_FNS_3, TECHARREST_DEP_FNS_4, TECHARREST_ID_1,
          TECHARREST_ID_2, TECHARREST_ID_3, TECHARREST_ID_4, TECHARREST_ID_5, TECHARREST_ID_ARBTR_1, TECHARREST_ID_ARBTR_2,
      TECHARREST_ID_ARBTR_3, TECHARREST_ID_ARBTR_4, TECHARREST_ID_ARBTR_5);
  private static final Set<ProductInstanceBlockType> TECHARREST_DEP_FNS = Set.of(TECHARREST_DEP_FNS_2, TECHARREST_DEP_FNS_3,
          TECHARREST_DEP_FNS_4);
  private static final Set<ProductInstanceBlockType> TECHARREST_FSSP = Set.of(TECHARREST_ID_1, TECHARREST_ID_2,
          TECHARREST_ID_3, TECHARREST_ID_4, TECHARREST_ID_5);
  private static final String JPY = "JPY";

  private final JooqProductInstanceBlockRepository productInstanceBlockRepository;
  private final TimeService timeService;

  public void validateArrest(ArrestRequestDto createTechArrestReqData, ProductInstanceEntity productInstance) {
    ArrestProductInstanceBlockDto productInstanceBlock = createTechArrestReqData.getData().getProductInstanceBlock();
    validateArrestCommon(productInstanceBlock, productInstance, ARREST_VALID_BLOCK_TYPES);
    checkAmountValueEqZero(productInstanceBlock.getAmount().getValue());
    checkArrestClass(productInstanceBlock);
  }

  public void validateTechArrest(TechArrestRequestDto requestData, ProductInstanceEntity productInstance) {
    TechArrestProductInstanceBlockDto productInstanceBlock = requestData.getData().getProductInstanceBlock();
    validateArrestCommon(productInstanceBlock, productInstance, TECH_ARREST_VALID_BLOCK_TYPES);
    //TODO заменить STUB_CLASS_ID на productInstance.getClassId()
    String classId = "STUB_CLASS_ID";
    String blockType = productInstanceBlock.getType();
    checkAmountValueGreaterThanZero(classId, blockType, productInstanceBlock.getAmount().getValue());
    checkProductClass(classId, blockType);
  }

  public ProductInstanceBlocksEntity validateCancelRequest(CancelRequestDto requestData) {
    CommonProductInstanceBlockDto productInstanceBlock = requestData.getData().getProductInstanceBlock();
    return validateExistingProdInstBlock(productInstanceBlock.getId(), requestData.getData().getId());
  }

  public void validateSuspension(SuspensionCourtBankruptDto requestData, List<ProductInstanceBlockType> validBlockTypes) {
    SuspensionCourtBankruptDataDto data = requestData.getData();
    String type = data.getProductInstanceBlock().getType();
    SuspensionCourtBankruptProdInstBlockDto productInstanceBlock = data.getProductInstanceBlock();
    checkType(productInstanceBlock.getType(), validBlockTypes);
    checkNotExistingProdInstBlock(productInstanceBlock.getId());
    if (Set.of(SUSPENSION_DEATH, BANKRUPT, SUSPENSION_FNS_00, SUSPENSION_FNS_02)
        .contains(ProductInstanceBlockType.getByNameIgnoringCase(type))) {
      checkNotExistingSuspensionBankrupt(UUID.fromString(data.getId()), type);
    }
  }

  private void checkNotExistingSuspensionBankrupt(UUID productInstanceId, String blockType) {
    if (productInstanceBlockRepository.existsByProductInstanceIdAndBlockTypeAndStatus(productInstanceId,
        blockType, ACTIVATED.getName())) {
      throw new BusinessServiceException(E917);
    }
  }

  private void checkAmountValueGreaterThanZero(String classId, String blockType, BigDecimal amountValue) {
    if (PRODUCT_TYPE_NS.equals(classId) && blockTypeIsNotOneOf(blockType, TECHARREST_FNS) && equalsToZero(amountValue)) {
      throw new BusinessServiceException(E905);
    }
  }

  private void checkProductClass(String classId, String blockType) {
    if ((PRODUCT_TYPE_NS.equals(classId) && blockTypeIsNotOneOf(blockType, TECHARREST_FNS)
            || (PRODUCT_TYPE_VKL.equals(classId) && blockTypeIsNotOneOf(blockType, TECHARREST_DEP_FNS)))
            && blockTypeIsNotOneOf(blockType, TECHARREST_FSSP)) {
      throw new BusinessServiceException(E925);
    }
  }

  private boolean blockTypeIsNotOneOf(String blockType, Set<ProductInstanceBlockType> types) {
    return types.stream().noneMatch(type -> type.name().equalsIgnoreCase(blockType));
  }

  public ProductInstanceBlocksEntity validateChangeRequest(ChangeReqDto requestData, ProductInstanceEntity productInstance) {
    ChangeReqProductInstanceBlockDto reqProdInstBlock = requestData.getData().getProductInstanceBlock();
    checkDirection(reqProdInstBlock.getDirection());
    //TODO productInstance.getDictCurrencyCode())
    checkDictCurrency(reqProdInstBlock.getAmount().getCurrency(), "RUB"); //TODO productInstance.getDictCurrencyCode()
    ProductInstanceBlocksEntity fetchedProdInstBlock = validateExistingProdInstBlockChangeReq(
            reqProdInstBlock.getId(),
            requestData.getData().getId());
    checkJpy(reqProdInstBlock.getAmount());

    //status Sleep
    if (SLEEP.getName().equals(fetchedProdInstBlock.getStatus())) {
      if (DEC.getFullName().equalsIgnoreCase(reqProdInstBlock.getDirection())
              || (reqProdInstBlock.getDirection() == null && equalsToZero(reqProdInstBlock.getAmount().getValue()))) {
        throw new BusinessServiceException(E912);
      }
      if (INC.getFullName().equalsIgnoreCase(reqProdInstBlock.getDirection())) {
        checkAmountValueEqZero(reqProdInstBlock.getAmount().getValue());
      }
    }

    //status Activated
    if (ACTIVATED.getName().equals(fetchedProdInstBlock.getStatus())) {
      if (reqProdInstBlock.getDirection() != null) {
        checkAmountValueEqZero(reqProdInstBlock.getAmount().getValue());
      } else if (reqProdInstBlock.getAmount().getValue().compareTo(fetchedProdInstBlock.getBlockAmount()) == 0) {
        throw new BusinessServiceException(E906);
      }
    }

    return fetchedProdInstBlock;
  }

  private void checkDirection(String direction) {
    if (direction != null && !Set.of(DEC.getFullName(), INC.getFullName()).contains(direction.toLowerCase(Locale.ROOT))) {
      throw new BusinessServiceException(E415);
    }
  }

  private void checkDictCurrency(String currency, String dictCurrencyCode) {
    if (!dictCurrencyCode.equalsIgnoreCase(currency)) {
      throw new BusinessServiceException(E906);
    }
  }

  private ProductInstanceBlocksEntity validateExistingProdInstBlockChangeReq(String id, String productId) {
    ProductInstanceBlocksEntity filteredBlock = validateExistingProdInstBlock(id, productId);

    if (ACTIVATED.getName().equals(filteredBlock.getStatus()) && filteredBlock.getEndDate() != null) {
      filteredBlock.setStatus(CLOSED.getName());
      productInstanceBlockRepository.save(filteredBlock);
      throw new BusinessServiceException(E905);
    }

    return filteredBlock;
  }

  private void validateArrestCommon(CommonArrestDto productInstanceBlock, ProductInstanceEntity productInstance,
                                    List<ProductInstanceBlockType> validBlockTypes) {
    checkType(productInstanceBlock.getType(), validBlockTypes);
    checkIgnor229Fz(productInstanceBlock);
    checkNotExistingProdInstBlock(productInstanceBlock.getId());
    checkJpy(productInstanceBlock.getAmount());
  }

  private void checkType(String requestBlockType, List<ProductInstanceBlockType> validBlockTypes) {
    if (validBlockTypes.stream().noneMatch(blockType -> blockType.name().equalsIgnoreCase(requestBlockType))) {
      throw new BusinessServiceException(E901);
    }
  }

  private void checkNotExistingProdInstBlock(String id) {
    if (productInstanceBlockRepository.existsByBlockGuid(UUID.fromString(id))) {
      throw new BusinessServiceException(E903);
    }
  }

  private void checkJpy(AmountDto amountDto) {
    if (JPY.equalsIgnoreCase(amountDto.getCurrency()) && amountDto.getValue().stripTrailingZeros().scale() > 0) {
      throw new BusinessServiceException(E915);
    }
  }

  private void checkAmountValueEqZero(BigDecimal amountValue) {
    if (equalsToZero(amountValue)) {
      throw new BusinessServiceException(E800);
    }
  }

  private static void checkArrestClass(ArrestProductInstanceBlockDto productInstanceBlock) {
    if (!Set.of("criminal", "administrative").contains(productInstanceBlock.getClassDto().toLowerCase(Locale.ROOT))) {
      throw new BusinessServiceException(E902);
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
        throw new BusinessServiceException(E404, emptyTag.toString());
      }
    }
  }

  private ProductInstanceBlocksEntity validateExistingProdInstBlock(String blockId, String productId) {
    List<ProductInstanceBlocksEntity> blocks = productInstanceBlockRepository.findByBlockGuid(blockId);

    if (blocks.isEmpty()) {
      throw new BusinessServiceException(E904);
    }

    ProductInstanceBlocksEntity blockWithMaxStartDate =
            blocks.stream().max(Comparator.comparing(ProductInstanceBlocksEntity::getStartDate)).get();

    long countOfBlocksWithMaxStartDate = blocks.stream()
            .filter(block -> block.getStartDate().equals(blockWithMaxStartDate.getStartDate()))
            .count();
    if (countOfBlocksWithMaxStartDate > 1) {
      throw new BusinessServiceException(E909);
    }

    if (CLOSED.getName().equals(blockWithMaxStartDate.getStatus())) {
      throw new BusinessServiceException(E905);
    }

    UUID blockProdInstId = blockWithMaxStartDate.getProductInstanceId();
    if (!Objects.equals(blockProdInstId.toString(), productId)) {
      throw new BusinessServiceException(E916, " " + blockProdInstId);
    }

    if (SLEEP.getName().equals(blockWithMaxStartDate.getStatus()) && blockWithMaxStartDate.getEndDate() == null) {
      blockWithMaxStartDate.setEndDate(timeService.getCurrentInstant());
      productInstanceBlockRepository.save(blockWithMaxStartDate);
    }

    return blockWithMaxStartDate;
  }

}
