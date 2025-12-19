package ru.vtb.rtls.ppsa.block.service.api.service.blocking.validator;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.jooq.DSLContext;
import org.jooq.impl.DSL;
import org.jooq.impl.DefaultConfiguration;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import ru.vtb.ppsa.block.ProductInstanceBlockType;
import ru.vtb.ppsa.block.model.dto.blocking.request.arrest.ArrestRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.cancel.CancelRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.change.ChangeReqDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.suspension.SuspensionDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.techarrest.TechArrestRequestDto;
import ru.vtb.rtls.ppsa.api.generator.exception.PpsaBusinessException;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;
import ru.vtb.rtls.ppsa.block.service.api.configuration.TimeTestConfiguration;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockRepository;
import ru.vtb.rtls.ppsa.block.service.api.service.validator.BlockingRequestValidator;
import ru.vtb.rtls.ppsa.dbmodel.enums.BlockType;
import ru.vtb.rtls.ppsa.dictionary.model.configuration.JooqDictionaryProperties;
import ru.vtb.rtls.ppsa.dictionary.model.generated.jooq.tables.pojos.Dict097Tbl1Entity;
import ru.vtb.rtls.ppsa.dictionary.model.repository.dict.Dict097Tbl1Repository;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceBlocksEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static ru.vtb.ppsa.block.model.dto.base.BlockingStatus.ACTIVATED;
import static ru.vtb.ppsa.block.model.dto.base.BlockingStatus.SLEEP;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = BlockingRequestValidatorTest.Config.class)
class BlockingRequestValidatorTest {
  private static final ObjectMapper mapper = new ObjectMapper();
  private static final ProductInstanceEntity PRODUCT_INSTANCE = new ProductInstanceEntity();

  @Autowired
  private BlockingRequestValidator blockingRequestValidator;
  @Autowired
  private TimeService timeService;
  @MockBean
  private JooqProductInstanceBlockRepository productInstanceBlockRepository;
  @MockBean
  private Dict097Tbl1Repository dict097Tbl1Repository;

  @BeforeEach
  void before() {
    PRODUCT_INSTANCE.setId(UUID.fromString("18316645-8913-43bc-b930-fad22480dde4"));
  }

  @Test
  @DisplayName("Успешная валидация ареста")
  void validateArrestSuccess() throws IOException {
    ArrestRequestDto arrestRequestDataDto =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/ArrestRequestDto.json"), ArrestRequestDto.class);
    when(dict097Tbl1Repository.findEntitiesByValues(any())).thenReturn(List.of(new Dict097Tbl1Entity().setOwnerBlock(ProductInstanceBlockType.ARREST_ID_ARBTR.name())));
    blockingRequestValidator.validateArrest(arrestRequestDataDto, PRODUCT_INSTANCE);
  }

  @Test
  @DisplayName("Неуспешная валидация ареста , ignore229FZ = false, не передан тег")
  void whenArrestEmptyTags_thenThrowsE404() throws IOException {
    ArrestRequestDto arrestRequestDataDto =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/ArrestRequestDtoEmptyTags.json"), ArrestRequestDto.class);
    when(dict097Tbl1Repository.findEntitiesByValues(any())).thenReturn(List.of(new Dict097Tbl1Entity().setOwnerBlock(ProductInstanceBlockType.ARREST_ID_ARBTR.name())));

    PpsaBusinessException exception = assertThrows(PpsaBusinessException.class,
        () -> blockingRequestValidator.validateArrest(arrestRequestDataDto, PRODUCT_INSTANCE));
    assertEquals(404, exception.getErrorCode());
    assertEquals("Не передан тег lwf k2 k3", exception.getMessage());
  }

  @Test
  @DisplayName("Успешная валидация тех ареста")
  void validateTechArrestSuccess() throws IOException {
    TechArrestRequestDto techArrestRequestDto =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/TechArrestRequestDto.json"), TechArrestRequestDto.class);
    when(dict097Tbl1Repository.findEntitiesByValues(any())).thenReturn(List.of(new Dict097Tbl1Entity().setOwnerBlock(ProductInstanceBlockType.TECHARREST_DEP_FNS_2.name())));
    blockingRequestValidator.validateTechArrest(techArrestRequestDto, PRODUCT_INSTANCE);
  }

  @Test
  @DisplayName("Неуспешная валидация тех ареста с неверным типом")
  void whenTechArrestIncorrectType_thenThrowsE901() throws IOException {
    TechArrestRequestDto techArrestRequestDto =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/TechArrestRequestDto.json"), TechArrestRequestDto.class);
    techArrestRequestDto.getData().getProductInstanceBlock().setType("wrong type");
    PpsaBusinessException businessServiceException = assertThrows(PpsaBusinessException.class, () ->
        blockingRequestValidator.validateTechArrest(techArrestRequestDto, PRODUCT_INSTANCE));
    assertEquals(901, businessServiceException.getErrorCode());
    assertEquals("В запросе указан некорректный тип блокировки", businessServiceException.getMessage());
  }

  @Test
  @DisplayName("Неуспешная валидация тех ареста когда такая блокировка уже существует")
  void whenTechArrestBlockingAlreadyExist_thenThrowsE903() throws IOException {
    TechArrestRequestDto techArrestRequestDto =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/TechArrestRequestDto.json"), TechArrestRequestDto.class);
    when(productInstanceBlockRepository.existsByBlockGuid(any())).thenReturn(true);
    when(dict097Tbl1Repository.findEntitiesByValues(any())).thenReturn(List.of(new Dict097Tbl1Entity().setOwnerBlock(ProductInstanceBlockType.TECHARREST_DEP_FNS_2.name())));
    PpsaBusinessException businessServiceException = assertThrows(PpsaBusinessException.class, () ->
        blockingRequestValidator.validateTechArrest(techArrestRequestDto, PRODUCT_INSTANCE));
    assertEquals(903, businessServiceException.getErrorCode());
    assertEquals("Блокировка с [id] уже существует в системе", businessServiceException.getMessage());
  }

  @Test
  @DisplayName("Неуспешная валидация ареста с некорректным классом")
  void whenArrestIncorrectClass_thenThrowsE902() throws IOException {
    ArrestRequestDto arrestRequestDataDto =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/ArrestRequestDto.json"), ArrestRequestDto.class);
    when(dict097Tbl1Repository.findEntitiesByValues(any())).thenReturn(List.of(new Dict097Tbl1Entity().setOwnerBlock(ProductInstanceBlockType.ARREST_ID_ARBTR.name())));
    arrestRequestDataDto.getData().getProductInstanceBlock().setClassDto("notcriminal");
    PpsaBusinessException businessServiceException = assertThrows(PpsaBusinessException.class, () ->
        blockingRequestValidator.validateArrest(arrestRequestDataDto, PRODUCT_INSTANCE));
    assertEquals(902, businessServiceException.getErrorCode());
    assertEquals("В запросе указано некорректное значение класса блокировки", businessServiceException.getMessage());
  }

  @Test
  @DisplayName("Успешная валидация приостановления")
  void validateSuspensionSuccess() throws IOException {
    SuspensionDto suspensionCourtBankruptDto =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/SuspensionRequestDto.json"), SuspensionDto.class);
    when(dict097Tbl1Repository.findEntitiesByValues(any())).thenReturn(List.of(new Dict097Tbl1Entity().setOwnerBlock(BlockType.SUSPENSION_DEATH.name())));
    blockingRequestValidator.validateSuspension(suspensionCourtBankruptDto);
  }

  @Test
  @DisplayName("Неуспешная валидация приостановления, блокировка такого типа уже установлена")
  void whenSuspensionAlreadyExists_thenThrowsE917() throws IOException {
    SuspensionDto suspensionDto =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/SuspensionRequestDto.json"), SuspensionDto.class);
    when(productInstanceBlockRepository.existsByProductInstanceIdAndBlockTypeAndStatus(any(),
        any(), any())).thenReturn(true);
    when(dict097Tbl1Repository.findEntitiesByValues(any())).thenReturn(List.of(new Dict097Tbl1Entity().setOwnerBlock(BlockType.SUSPENSION_DEATH.name())));
    PpsaBusinessException thrown = Assertions.assertThrows(PpsaBusinessException.class,
        () -> blockingRequestValidator.validateSuspension(suspensionDto));
    assertEquals(917, thrown.getErrorCode());
    assertEquals("Блокировка такого типа уже установлена", thrown.getMessage());
  }

  @Test
  @DisplayName("Неуспешное изменение блокировки, найдено более одной блокировки")
  void whenChangeReqMoreThanOneMaxStartDateBlock_thenThrowsE909() throws IOException {
    ChangeReqDto changeReq =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/ChangeRequestDtoIncr.json"), ChangeReqDto.class);
    List<ProductInstanceBlocksEntity> blockList = new ArrayList<>();
    ProductInstanceBlocksEntity productInstanceBlockWithStartDate = new ProductInstanceBlocksEntity().setStartDate(timeService.getCurrentInstant());
    blockList.add(productInstanceBlockWithStartDate);
    blockList.add(productInstanceBlockWithStartDate);
    when(productInstanceBlockRepository.findByBlockGuid(any())).thenReturn(blockList);
    PpsaBusinessException thrown =
        Assertions.assertThrows(PpsaBusinessException.class, () -> blockingRequestValidator.validateChangeRequest(changeReq, PRODUCT_INSTANCE));
    assertEquals(909, thrown.getErrorCode());
    assertEquals("Найдено более одной блокировки.", thrown.getMessage());
  }

  @Test
  @DisplayName("Неуспешное изменение блокировки, отсутствует изменение в сумме блокировки")
  void whenChangeReqMoreThanOneMaxStartDateBlock_thenThrowsE906() throws IOException {
    ChangeReqDto changeReq =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/ChangeRequestDtoIncr.json"), ChangeReqDto.class);
    changeReq.getData().getProductInstanceBlock().setDirection(null);
    List<ProductInstanceBlocksEntity> blockList = new ArrayList<>();
    ProductInstanceBlocksEntity productInstanceBlockWithStartDateMin =
        new ProductInstanceBlocksEntity().setStartDate(timeService.getCurrentInstant()).setBlockAmount(new BigDecimal(6));
    ProductInstanceBlocksEntity productInstanceBlockWithStartDateMax =
        new ProductInstanceBlocksEntity()
            .setStartDate(timeService.getCurrentInstant().plusSeconds(10))
            .setBlockAmount(new BigDecimal(2))
            .setProductInstanceId(UUID.fromString("18316645-8913-43bc-b930-fad22480dde4"))
            .setStatus(ACTIVATED.getName());
    blockList.add(productInstanceBlockWithStartDateMin);
    blockList.add(productInstanceBlockWithStartDateMax);
    when(productInstanceBlockRepository.findByBlockGuid(any())).thenReturn(blockList);
    PpsaBusinessException thrown =
        Assertions.assertThrows(PpsaBusinessException.class, () -> blockingRequestValidator.validateChangeRequest(changeReq, PRODUCT_INSTANCE));
    assertEquals(906, thrown.getErrorCode());
    assertEquals("Отсутствует изменение в сумме блокировки", thrown.getMessage());
  }

  @Test
  @DisplayName("Неуспешное изменение блокировки, блокировка закрыта")
  void whenChangeReqClosedBlock_thenThrowsE905() throws IOException {
    ChangeReqDto ChangeReq =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/ChangeRequestDtoIncr.json"), ChangeReqDto.class);
    List<ProductInstanceBlocksEntity> blockList = new ArrayList<>();
    ProductInstanceBlocksEntity productInstanceBlockWithStartDate = new ProductInstanceBlocksEntity().setStartDate(timeService.getCurrentInstant()).setStatus("Closed");
    blockList.add(productInstanceBlockWithStartDate);
    when(productInstanceBlockRepository.findByBlockGuid(any())).thenReturn(blockList);
    PpsaBusinessException thrown =
        Assertions.assertThrows(PpsaBusinessException.class, () -> blockingRequestValidator.validateChangeRequest(ChangeReq, PRODUCT_INSTANCE));
    assertEquals(905, thrown.getErrorCode());
    assertEquals("Блокировка закрыта", thrown.getMessage());
  }


  @Test
  @DisplayName("Неуспешное изменение блокировки, блокировка связана с другим экземпляром продукта")
  void whenChangeReqBlockIdDiffProductInstanceId_thenThrowsE916() throws IOException {
    ChangeReqDto ChangeReq =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/ChangeRequestDtoIncr.json"), ChangeReqDto.class);
    List<ProductInstanceBlocksEntity> blockList = new ArrayList<>();
    ProductInstanceEntity productInstance = new ProductInstanceEntity();
    productInstance.setId(UUID.fromString("475db9ab-72a9-4a05-8ed2-e17af5c51810"));
    ProductInstanceBlocksEntity productInstanceBlockWithStartDate = new ProductInstanceBlocksEntity()
        .setStartDate(timeService.getCurrentInstant())
        .setProductInstanceId(productInstance.getId());
    blockList.add(productInstanceBlockWithStartDate);
    when(productInstanceBlockRepository.findByBlockGuid(any())).thenReturn(blockList);
    PpsaBusinessException thrown =
        Assertions.assertThrows(PpsaBusinessException.class, () -> blockingRequestValidator.validateChangeRequest(ChangeReq, PRODUCT_INSTANCE));
    assertEquals(916, thrown.getErrorCode());
    assertEquals("Блокировка связана с другим экземпляром продукта 475db9ab-72a9-4a05-8ed2-e17af5c51810", thrown.getMessage());
  }

  @Test
  @DisplayName("Неуспешное изменение блокировки, блокировка не найдена")
  void whenChangeReqBlockNotFound_thenThrowsE904() throws IOException {
    ChangeReqDto ChangeReq =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/ChangeRequestDtoIncr.json"), ChangeReqDto.class);
    List<ProductInstanceBlocksEntity> blockList = new ArrayList<>();
    when(productInstanceBlockRepository.findByBlockGuid(any())).thenReturn(blockList);
    PpsaBusinessException thrown =
        Assertions.assertThrows(PpsaBusinessException.class, () -> blockingRequestValidator.validateChangeRequest(ChangeReq, PRODUCT_INSTANCE));
    assertEquals(904, thrown.getErrorCode());
    assertEquals("Блокировка с [id] не найдена", thrown.getMessage());
  }

  @Test
  @DisplayName("Неуспешное изменение блокировки в статусе Sleep с направлением decrease и без изменения в сумме")
  void whenChangeReqSleepDecrAmountZero_thenThrowsE906() throws IOException {
    ChangeReqDto ChangeReq =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/ChangeRequestDtoDecr.json"), ChangeReqDto.class);
    List<ProductInstanceBlocksEntity> blockList = new ArrayList<>();
    ProductInstanceBlocksEntity productInstanceBlockWithStartDate = new ProductInstanceBlocksEntity()
        .setStartDate(timeService.getCurrentInstant())
        .setStatus("Sleep")
        .setProductInstanceId(PRODUCT_INSTANCE.getId());
    blockList.add(productInstanceBlockWithStartDate);
    when(productInstanceBlockRepository.findByBlockGuid(any())).thenReturn(blockList);
    PpsaBusinessException thrown =
        Assertions.assertThrows(PpsaBusinessException.class, () -> blockingRequestValidator.validateChangeRequest(ChangeReq, PRODUCT_INSTANCE));
    assertEquals(800, thrown.getErrorCode());
    assertEquals("Не пройден форматно-логический контроль (ФЛК), валюта не в рублях", thrown.getMessage());
  }

  @Test
  @DisplayName("Неуспешное изменение блокировки в статусе Activated без направления и без изменения в сумме")
  void whenChangeReqActivatedNoDirectNoAmountValueDiff_thenThrowsE910() throws IOException {
    ChangeReqDto ChangeReq =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/ChangeRequestDtoDecr.json"), ChangeReqDto.class);
    ChangeReq.getData().getProductInstanceBlock().setDirection(null);
    List<ProductInstanceBlocksEntity> blockList = new ArrayList<>();
    ProductInstanceBlocksEntity productInstanceBlockWithStartDate = new ProductInstanceBlocksEntity()
        .setStartDate(timeService.getCurrentInstant())
        .setStatus("Activated")
        .setProductInstanceId(PRODUCT_INSTANCE.getId())
        .setBlockAmount(BigDecimal.valueOf(2.00).setScale(2, RoundingMode.HALF_UP));
    blockList.add(productInstanceBlockWithStartDate);
    when(productInstanceBlockRepository.findByBlockGuid(any())).thenReturn(blockList);
    PpsaBusinessException thrown =
        Assertions.assertThrows(PpsaBusinessException.class, () -> blockingRequestValidator.validateChangeRequest(ChangeReq, PRODUCT_INSTANCE));
    assertEquals(800, thrown.getErrorCode());
    assertEquals("Не пройден форматно-логический контроль (ФЛК), валюта не в рублях", thrown.getMessage());
  }

  @Test
  @DisplayName("Успешная валидация изменения")
  void validateChangeRequestSuccess() throws IOException {
    ChangeReqDto ChangeReq =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/ChangeRequestDtoIncr.json"), ChangeReqDto.class);
    ProductInstanceBlocksEntity ProductInstanceBlocksEntity = new ProductInstanceBlocksEntity();
    ProductInstanceBlocksEntity.setStatus(SLEEP.getName());
    ProductInstanceBlocksEntity.setProductInstanceId(PRODUCT_INSTANCE.getId());
    ProductInstanceBlocksEntity.setStartDate(Instant.now());
    List<ProductInstanceBlocksEntity> blockList = List.of(ProductInstanceBlocksEntity);
    when(productInstanceBlockRepository.findByBlockGuid(any())).thenReturn(blockList);
    blockingRequestValidator.validateChangeRequest(ChangeReq, PRODUCT_INSTANCE);
  }

  @Test
  @DisplayName("Успешная валидация отмены")
  void validateCancelRequestSuccess() throws IOException {
    CancelRequestDto cancelRequestDto =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/CancelRequestDto.json"), CancelRequestDto.class);
    ProductInstanceBlocksEntity ProductInstanceBlocksEntity = new ProductInstanceBlocksEntity();
    ProductInstanceBlocksEntity.setStatus(ACTIVATED.getName());
    ProductInstanceBlocksEntity.setProductInstanceId(PRODUCT_INSTANCE.getId());
    ProductInstanceBlocksEntity.setStartDate(Instant.now());
    List<ProductInstanceBlocksEntity> blockList = List.of(ProductInstanceBlocksEntity);
    when(productInstanceBlockRepository.findByBlockGuid(any())).thenReturn(blockList);
    blockingRequestValidator.validateCancelRequest(cancelRequestDto);
  }

  @Configuration
  @Import(TimeTestConfiguration.class)
  static class Config {
    @Bean
    TimeService timeService(Clock clock) {
      return new TimeService(clock);
    }

    @Bean
    BlockingRequestValidator blockingRequestValidator(
            JooqProductInstanceBlockRepository jooqProductInstanceBlockRepository,
            Dict097Tbl1Repository  dict097Tbl1Repository
    ) {
      return new BlockingRequestValidator(jooqProductInstanceBlockRepository, dict097Tbl1Repository);
    }
  }

}