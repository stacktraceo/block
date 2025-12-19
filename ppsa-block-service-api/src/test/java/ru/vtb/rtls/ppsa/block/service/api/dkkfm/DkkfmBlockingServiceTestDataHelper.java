package ru.vtb.rtls.ppsa.block.service.api.dkkfm;

import org.instancio.Instancio;
import org.mockito.internal.util.Supplier;
import ru.vtb.ppsa.block.ProductInstanceBlockType;
import ru.vtb.ppsa.block.model.dto.base.BlockingStatus;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.AccountDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.CardDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.DkkfmRequestDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.ProductDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.RequestDetailsDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.enums.BlockType;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.enums.RequestType;
import ru.vtb.rtls.ppsa.dbmodel.enums.InstanceStatus;
import ru.vtb.rtls.ppsa.dictionary.model.generated.jooq.tables.pojos.CsrbProductEntity;
import ru.vtb.rtls.ppsa.dictionary.model.generated.jooq.tables.pojos.Dict097Tbl1Entity;
import ru.vtb.rtls.ppsa.dictionary.model.generated.jooq.tables.pojos.DictBranchesEntity;
import ru.vtb.rtls.ppsa.dictionary.model.generated.jooq.tables.pojos.DictCurrenciesEntity;
import ru.vtb.rtls.ppsa.dictionary.model.generated.jooq.tables.pojos.DictGsRegtypesEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceBlocksEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegistersEntity;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.instancio.Select.field;

public class DkkfmBlockingServiceTestDataHelper {

  private static final String PPSA = "PPSA";

  public static Supplier<RequestDetailsDto> REQUEST_DETAILS_DTO = () ->
      Instancio.of(RequestDetailsDto.class)
          .set(field("requestId"), UUID.randomUUID().toString())
          .set(field("clientId"), UUID.randomUUID().toString())
          .create();

  public static Supplier<AccountDto> ACCOUNT_DTO = () ->
      Instancio.of(AccountDto.class)
          .set(field("systemCode"), PPSA)
          .set(field("clientId"), UUID.randomUUID().toString())
          .create();

  public static Supplier<CardDto> CARD_DTO = () ->
      Instancio.of(CardDto.class)
          .set(field("systemCode"), PPSA)
          .set(field("clientId"), UUID.randomUUID().toString())
          .create();

  public static Supplier<DkkfmRequestDto> DKKFM_REQUEST_DTO = () ->
      Instancio.of(DkkfmRequestDto.class)
          .set(field("accounts"), List.of(ACCOUNT_DTO.get()))
          .set(field("cards"), List.of(CARD_DTO.get()))
          .create();

  public static Supplier<ProductDto> PRODUCT_DTO = () ->
      Instancio.of(ProductDto.class)
          .set(field("blockId"), UUID.randomUUID().toString())
          .set(field("productDate"), Instant.MIN)
          .set(field("systemName"), PPSA)
          .set(field("clientId"), UUID.randomUUID().toString())
          .ignore(field("blockResult"))
          .ignore(field("errorDescription"))
          .create();

  public static Supplier<ProductInstanceEntity> PRODUCT_INSTANCE_ENTITY = () ->
      Instancio.of(ProductInstanceEntity.class)
          .set(field("dictBranches"), UUID.randomUUID())
          .set(field("mdmIdOwner"), "111222333")
          .create();

  public static Supplier<RegistersEntity> REGISTERS_ENTITY = () ->
      Instancio.of(RegistersEntity.class)
          .set(field("accGlobalId"), UUID.randomUUID())
          .create();

  public static Supplier<ProductInstanceBlocksEntity> PRODUCT_INSTANCE_BLOCK_ENTITY = () ->
      Instancio.of(ProductInstanceBlocksEntity.class)
          .set(field("id"), UUID.randomUUID())
          .create();
  public static Supplier<DictCurrenciesEntity> DICT_CURRENCIES_ENTITY = () ->
          Instancio.of(DictCurrenciesEntity.class)
                  .set(field("id"), UUID.randomUUID())
                  .create();

  public static Supplier<DictGsRegtypesEntity> DICT_GS_REGTYPES_ENTITY = () ->
          Instancio.of(DictGsRegtypesEntity.class)
                  .set(field("id"), UUID.randomUUID())
                  .create();

  public static Supplier<DictBranchesEntity> DICT_BRANCHES_ENTITY = () ->
          Instancio.of(DictBranchesEntity.class)
                  .set(field("id"), UUID.randomUUID())
                  .create();

  public static Supplier<CsrbProductEntity> CSRB_PRODUCT_ENTITY = () ->
          Instancio.of(CsrbProductEntity.class)
                  .set(field("id"), UUID.randomUUID())
                  .create();

  public static Supplier<Dict097Tbl1Entity> DICT_097 = () ->
          Instancio.of(Dict097Tbl1Entity.class)
                  .set(field(Dict097Tbl1Entity::getId), UUID.randomUUID())
                  .set(field(Dict097Tbl1Entity::getDebitBlock), "a")
                  .set(field(Dict097Tbl1Entity::getCreditBlock), "a")
                  .set(field(Dict097Tbl1Entity::getOvercomeBlock), "a")
                  .create();

  public static DkkfmRequestDto getDkkfmRequestDto(List<ProductDto> products, RequestDetailsDto requestDetailsDto) {
    DkkfmRequestDto dkkfmRequestDto = DKKFM_REQUEST_DTO.get();
    dkkfmRequestDto.setProducts(products);
    dkkfmRequestDto.setRequest(requestDetailsDto);
    return dkkfmRequestDto;
  }

  public static RequestDetailsDto getRequestDetailsDto(RequestType requestType, BlockType blockType, Instant requestDate) {
    RequestDetailsDto requestDetailsDto = REQUEST_DETAILS_DTO.get();
    requestDetailsDto.setRequestDate(requestDate);
    requestDetailsDto.setRequestType(requestType);
    requestDetailsDto.setTypeBlockLine(blockType);
    return requestDetailsDto;
  }

  public static ProductDto getProductDto(UUID productId) {
    ProductDto productDto = PRODUCT_DTO.get();
    productDto.setProductId(productId);
    return productDto;
  }

  static ProductInstanceEntity getProductInstance(UUID id, InstanceStatus status) {
    ProductInstanceEntity instance = PRODUCT_INSTANCE_ENTITY.get();
    instance.setId(id);
    instance.setStatus(status);
    return instance;
  }

  static RegistersEntity getProductInstanceRegister(ProductInstanceEntity productInstance) {
    RegistersEntity register = REGISTERS_ENTITY.get();
    register.setProductInstanceId(productInstance.getId());
    return register;
  }

  static ProductInstanceBlocksEntity getProductInstanceBlock(ProductInstanceEntity productInstance, BlockType blockType, Instant changeDate, BlockingStatus status) {
    ProductInstanceBlocksEntity block = PRODUCT_INSTANCE_BLOCK_ENTITY.get();
    block.setProductInstanceId(productInstance.getId());
    block.setBlockType(ru.vtb.rtls.ppsa.dbmodel.enums.BlockType.valueOf(blockType.name()));
    block.setChangeDate(changeDate);
    block.setStatus(status.getName());
    return block;
  }
}
