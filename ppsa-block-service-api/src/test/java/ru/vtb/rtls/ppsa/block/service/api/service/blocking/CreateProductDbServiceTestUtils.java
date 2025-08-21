package ru.vtb.rtls.ppsa.block.service.api.service.blocking;

import org.hamcrest.Matcher;
import org.mockito.ArgumentCaptor;
import ru.vtb.ppsa.block.api.rest.model.CreateDbArrestReq;
import ru.vtb.ppsa.block.api.rest.model.CreateDbArrestReqData;
import ru.vtb.ppsa.block.api.rest.model.CreateDbArrestReqDataAllOfProductInstanceBlock;
import ru.vtb.ppsa.block.api.rest.model.CreateDbArrestResp;
import ru.vtb.ppsa.block.api.rest.model.OwnerRef;
import ru.vtb.ppsa.block.base.BlockingStatus;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqRegistersRepository;
import ru.vtb.rtls.ppsa.dbmodel.enums.InstanceStatus;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceBlocksEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.records.RegistersRecord;

import java.time.Instant;
import java.util.Collections;
import java.util.UUID;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constants.Systems.ASAF;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constants.Systems.MDMP;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constants.Systems.PPSA;

public class CreateProductDbServiceTestUtils {
  static final String DB_FULL_CODE = "DB_FULL";
  static final String DB_CLIENT_CODE = "DB_CLIENT";
  static final UUID SOME_MAIN_REGISTER_ID = UUID.randomUUID();
  static final UUID SOME_MAIN_REGISTER_ACC_GLOBAL_ID = UUID.randomUUID();
  static final UUID SOME_PRODUCT_INSTANCE_ID = UUID.randomUUID();
  static final String SOME_PRODUCT_OWNER_MDM_ID = "1234567890";
  static final UUID SOME_REQUEST_BLOCK_GUID = UUID.randomUUID();
  static final UUID SOME_CLIENT_BLOCK_ID = UUID.randomUUID();
  static final UUID SOME_FULL_BLOCK_ID = UUID.randomUUID();

  static void setUpMocks(JooqProductInstanceBlockRepository productInstanceBlockRepository,
                         JooqProductInstanceRepository productInstanceRepository,
                         JooqRegistersRepository registersRepository,
                         String createdBlockTypeCode, String closedBlockTypeCode) {
    when(registersRepository.findByIdProductInstanceId(eq(SOME_PRODUCT_INSTANCE_ID)))
        .thenReturn(getRegisterEntity(SOME_MAIN_REGISTER_ID, SOME_MAIN_REGISTER_ACC_GLOBAL_ID));
    when(productInstanceBlockRepository.existsByProductInstanceIdAndBlockTypeAndStatus(eq(SOME_PRODUCT_INSTANCE_ID), eq(createdBlockTypeCode),
        eq(BlockingStatus.ACTIVATED.getName())))
        .thenReturn(false);

    when(productInstanceBlockRepository.save(any(ProductInstanceBlocksEntity.class)))
        .thenReturn(getProductInstanceBlockEntity(SOME_REQUEST_BLOCK_GUID));
    when(productInstanceBlockRepository.findAllByProductInstanceIdAndBlockTypeAndStatus(eq(SOME_PRODUCT_INSTANCE_ID), eq(closedBlockTypeCode),
        eq(BlockingStatus.ACTIVATED.getName())))
        .thenReturn(Collections.emptyList());
    doAnswer(invocationOnMock -> {
      ProductInstanceBlocksEntity ProductInstanceBlocksEntity = (ProductInstanceBlocksEntity) invocationOnMock.getArguments()[0];
      ProductInstanceBlocksEntity.setStartDate(Instant.now());
      return ProductInstanceBlocksEntity;
    }).when(productInstanceBlockRepository).save(any(ProductInstanceBlocksEntity.class));
  }

  static void verifyBlockIsClosed(JooqProductInstanceBlockRepository productInstanceBlockRepository, UUID id) {
    verify(productInstanceBlockRepository).updateById(eq(id), eq("Closed"), any(Instant.class));
  }

  static void verifyMainRegisterIsReceived(JooqRegistersRepository registersRepository) {
    verify(registersRepository).findByProductInstanceIdAndIsMainIsTrueAndEndDateIsNull(eq(SOME_PRODUCT_INSTANCE_ID));
  }

  static void verifyNewBlockIsCreated(JooqProductInstanceBlockRepository productInstanceBlockRepository, String createdBlockTypeCode) {
    ArgumentCaptor<ProductInstanceBlocksEntity> captor = ArgumentCaptor.captor();
    verify(productInstanceBlockRepository).save(captor.capture());
    ProductInstanceBlocksEntity ProductInstanceBlocksEntity = captor.getValue();
    assertThat(ProductInstanceBlocksEntity.getProductInstanceId(), equalTo(SOME_PRODUCT_INSTANCE_ID));
    assertThat(ProductInstanceBlocksEntity.getBlockGuid(), equalTo(SOME_REQUEST_BLOCK_GUID));
    assertThat(ProductInstanceBlocksEntity.getBlockType(), equalTo(createdBlockTypeCode));
    assertThat(ProductInstanceBlocksEntity.getStatus(), equalTo("Activated"));
    assertThat(ProductInstanceBlocksEntity.getStartDate(), notNullValue());
    assertThat(ProductInstanceBlocksEntity.getFirstBlock(), notNullValue());
    assertThat(ProductInstanceBlocksEntity.getSystem(), equalTo("ASAF"));
  }

  static ProductInstanceBlocksEntity getProductInstanceBlockEntity(UUID id) {
    ProductInstanceBlocksEntity ProductInstanceBlocksEntity = new ProductInstanceBlocksEntity();
    ProductInstanceBlocksEntity.setId(id);
    return ProductInstanceBlocksEntity;
  }

  static CreateDbArrestReqData getRequestData(String blockType) {
    return getRequestData(blockType, SOME_PRODUCT_INSTANCE_ID, SOME_PRODUCT_OWNER_MDM_ID, SOME_REQUEST_BLOCK_GUID);
  }

  static CreateDbArrestReq getRequest(String blockType) {
    CreateDbArrestReq createDbArrestReq = new CreateDbArrestReq();
    createDbArrestReq.setData(getRequestData(blockType));
    return createDbArrestReq;
  }

  static CreateDbArrestReqData getRequestData(String blockType, UUID productInstanceId, String productOwnerMdmId, UUID blockGuid) {
    CreateDbArrestReqData data = new CreateDbArrestReqData();
    data.setId(productInstanceId.toString());
    data.setSystem(PPSA);

    OwnerRef productOwnerDto = new OwnerRef();
    productOwnerDto.setId(productOwnerMdmId);
    productOwnerDto.setSystem(MDMP);

    CreateDbArrestReqDataAllOfProductInstanceBlock ProductInstanceBlocksEntity = new CreateDbArrestReqDataAllOfProductInstanceBlock();
    ProductInstanceBlocksEntity.setId(blockGuid.toString());
    ProductInstanceBlocksEntity.setSystem(ASAF);
    ProductInstanceBlocksEntity.setType(blockType);

    data.setProductOwner(productOwnerDto);
    data.setProductInstanceBlock(ProductInstanceBlocksEntity);

    return data;
  }

  static void assertResponse(CreateDbArrestResp responseDataDto) {
    assertResponse(responseDataDto, SOME_PRODUCT_INSTANCE_ID, equalTo(SOME_REQUEST_BLOCK_GUID.toString()), SOME_MAIN_REGISTER_ID,
        SOME_MAIN_REGISTER_ACC_GLOBAL_ID);
  }

  static void assertResponse(CreateDbArrestResp responseDataDto, UUID productInstanceId, Matcher<String> blockIdMatcher,
                             UUID mainRegisterId, UUID mainRegisterAccGlobalId) {
    assertThat(responseDataDto.getId(), equalTo(productInstanceId.toString()));
    assertThat(responseDataDto.getSystem(), equalTo(PPSA));
    assertThat(responseDataDto.getExecuteDate(), notNullValue());
    assertThat(responseDataDto.getProductInstanceBlock().getId(), blockIdMatcher);
    assertThat(responseDataDto.getProductInstanceBlock().getSystem(), equalTo("ASAF"));
    assertThat(responseDataDto.getProductInstanceAccount().getId(), equalTo(mainRegisterId.toString()));
    assertThat(responseDataDto.getProductInstanceAccount().getSystem(), equalTo("PPSA"));
    assertThat(responseDataDto.getProductInstanceAccount().getAccount(), notNullValue());
    assertThat(responseDataDto.getProductInstanceAccount().getAccount().getId(), equalTo(mainRegisterAccGlobalId.toString()));
    assertThat(responseDataDto.getProductInstanceAccount().getAccount().getSystem(), equalTo("PPSA"));
  }

  static ProductInstanceEntity getProductInstanceEntity(InstanceStatus status) {
    ProductInstanceEntity productInstance = new ProductInstanceEntity();
    productInstance.setId(SOME_PRODUCT_INSTANCE_ID);
    productInstance.setStatus(status);
    productInstance.setMdmIdOwner(SOME_PRODUCT_OWNER_MDM_ID.toString());
    return productInstance;
  }
  static ProductInstanceEntity getProductInstanceEntity(InstanceStatus status, UUID id, String ownerId) {
    ProductInstanceEntity productInstance = new ProductInstanceEntity();
    productInstance.setId(id);
    productInstance.setStatus(status);
    productInstance.setMdmIdOwner(ownerId);
    return productInstance;
  }

  static RegistersRecord getRegisterEntity(UUID id, UUID accGlobalId) {
    RegistersRecord productInstanceRegister = new RegistersRecord();
    productInstanceRegister.setId(id);
    productInstanceRegister.setAccGlobalId(accGlobalId);
    return productInstanceRegister;
  }
}
