package ru.vtb.rtls.ppsa.block.service.api.integration;


import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.junit.Assert;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import ru.vtb.omni.audit.core.properties.AuditMsProperties;
import ru.vtb.ppsa.block.ProductInstanceBlockType;
import ru.vtb.ppsa.block.model.dto.BaseRequestDto;
import ru.vtb.ppsa.block.model.dto.BaseResponseDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.arrest.ArrestRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.cancel.CancelRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.techarrest.TechArrestRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.BlockingResponseDto;
import ru.vtb.ppsa.block.resource.BlockingResource;
import ru.vtb.rtls.ppsa.api.generator.exception.PpsaBusinessException;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;
import ru.vtb.rtls.ppsa.block.service.api.configuration.BaseApplicationTest;
import ru.vtb.rtls.ppsa.block.service.api.controller.BlockingController;
import ru.vtb.rtls.ppsa.block.service.api.facade.BlockingServiceFacade;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqOperationsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockFlagsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqRegisterValueRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqRegistersRepository;
import ru.vtb.rtls.ppsa.block.service.api.service.BlockingProcessingService;
import ru.vtb.rtls.ppsa.block.service.api.service.BlockingService;
import ru.vtb.rtls.ppsa.block.service.api.service.CreateProductDbService;
import ru.vtb.rtls.ppsa.block.service.api.service.EventBuilderService;
import ru.vtb.rtls.ppsa.block.service.api.service.dkkfm.DkkfmBlockingService;
import ru.vtb.rtls.ppsa.block.service.api.service.dkkfm.DkkfmBlockingServiceFacade;
import ru.vtb.rtls.ppsa.calcbalance.model.dto.AvailableBalanceDto;
import ru.vtb.rtls.ppsa.calcbalance.service.CalcBalanceBalanceAvailableService;
import ru.vtb.rtls.ppsa.dbmodel.collector.CommonEntityCollectorFactory;
import ru.vtb.rtls.ppsa.dbmodel.enums.BalanceTypeValues;
import ru.vtb.rtls.ppsa.dbmodel.enums.BlockType;
import ru.vtb.rtls.ppsa.dbmodel.enums.InstanceStatus;
import ru.vtb.rtls.ppsa.dictionary.model.generated.jooq.tables.pojos.CsrbProductEntity;
import ru.vtb.rtls.ppsa.dictionary.model.generated.jooq.tables.pojos.CurrentOperDaysEntity;
import ru.vtb.rtls.ppsa.dictionary.model.generated.jooq.tables.pojos.Dict097Tbl1Entity;
import ru.vtb.rtls.ppsa.dictionary.model.generated.jooq.tables.pojos.DictBranchesEntity;
import ru.vtb.rtls.ppsa.dictionary.model.generated.jooq.tables.pojos.DictCurrenciesEntity;
import ru.vtb.rtls.ppsa.dictionary.model.generated.jooq.tables.pojos.DictGsRegtypesEntity;
import ru.vtb.rtls.ppsa.dictionary.model.repository.CsrbProductRepository;
import ru.vtb.rtls.ppsa.dictionary.model.repository.CurrentOperDaysRepository;
import ru.vtb.rtls.ppsa.dictionary.model.repository.dict.Dict097Tbl1Repository;
import ru.vtb.rtls.ppsa.dictionary.model.repository.dict.DictBranchesRepository;
import ru.vtb.rtls.ppsa.dictionary.model.repository.dict.DictCurrenciesRepository;
import ru.vtb.rtls.ppsa.dictionary.model.repository.dict.DictGsRegtypesRepository;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceBlocksEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceFlagsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegisterValuesEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegistersEntity;
import ru.vtb.rtls.ppsa.observability.audit.aspect.SingleMessageAuditAspect;
import ru.vtb.rtls.ppsa.observability.audit.resolver.SingleMessageServletWebAdditionalParamResolver;
import ru.vtb.rtls.ppsa.observability.audit.service.SingleMessageAuditService;
import com.fasterxml.jackson.databind.JsonNode;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.http.HttpHeaders;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static ru.vtb.rtls.ppsa.block.service.api.dkkfm.DkkfmBlockingServiceTestDataHelper.CSRB_PRODUCT_ENTITY;
import static ru.vtb.rtls.ppsa.block.service.api.dkkfm.DkkfmBlockingServiceTestDataHelper.DICT_097;
import static ru.vtb.rtls.ppsa.block.service.api.dkkfm.DkkfmBlockingServiceTestDataHelper.DICT_BRANCHES_ENTITY;
import static ru.vtb.rtls.ppsa.block.service.api.dkkfm.DkkfmBlockingServiceTestDataHelper.DICT_CURRENCIES_ENTITY;
import static ru.vtb.rtls.ppsa.block.service.api.dkkfm.DkkfmBlockingServiceTestDataHelper.DICT_GS_REGTYPES_ENTITY;
import static ru.vtb.rtls.ppsa.block.service.api.repository.RepositoriesCrudTestDataHelper.PRODUCT_INSTANCE_ENTITY;
import static ru.vtb.rtls.ppsa.block.service.api.repository.RepositoriesCrudTestDataHelper.PRODUCT_INSTANCE_FLAGS_ENTITY;
import static ru.vtb.rtls.ppsa.block.service.api.repository.RepositoriesCrudTestDataHelper.REGISTERS_ENTITY;
import static ru.vtb.rtls.ppsa.block.service.api.repository.RepositoriesCrudTestDataHelper.REGISTER_VALUES_ENTITY;

public class BlockingIntegrationTest extends BaseApplicationTest {

  private static final ObjectMapper mapper = new ObjectMapper();

  @Autowired
  private TestRestTemplate restTemplate;
  @Autowired
  private JooqProductInstanceRepository productInstanceRepository;
  @Autowired
  private JooqRegistersRepository registerRepository;

  @Autowired
  private JooqOperationsRepository operationsRepository;

  @Autowired
  private JooqRegisterValueRepository registersValueRepository;

  @Autowired
  private JooqProductInstanceBlockRepository productInstanceBlockRepository;

  @Autowired
  private JooqProductInstanceBlockFlagsRepository jooqProductInstanceBlockFlagsRepository;


  @Autowired
  private EntityManager entityManager;

  @Autowired
  private TransactionTemplate transactionTemplate;

  @Autowired
  private PlatformTransactionManager transactionManager;

  @Autowired
  private Clock clock;

  @Autowired
  private TimeService timeService;

  @Autowired
  private BlockingProcessingService blockingProcessingService;

  @Autowired
  private BlockingServiceFacade blockingServiceFacade;

  @Autowired
  private BlockingResource blockingController;

  @Autowired
  private BlockingService blockingService;

  @Autowired
  private CalcBalanceBalanceAvailableService calcBalanceAvailableService;

  @MockitoBean
  private CreateProductDbService createProductDbService;

  @MockitoBean
  private DkkfmBlockingService ddkfmBlockingService;

  @MockitoBean
  private DkkfmBlockingServiceFacade dkkfmBlockingServiceFacade;

  @MockitoBean
  private AuditMsProperties auditMsProperties;

  @MockitoBean
  private SingleMessageAuditAspect singleMessageAuditAspect;

  @MockitoBean
  private SingleMessageAuditService singleMessageAuditService;

  @Autowired
  private EventBuilderService eventBuilderService;

  @Autowired
  private CommonEntityCollectorFactory commonEntityCollectorFactory;

  @Autowired
  private DictCurrenciesRepository dictCurrenciesRepository;

  @Autowired
  private DictGsRegtypesRepository dictGsRegtypesRepository;

  @Autowired
  private DictBranchesRepository dictBranchesRepository;

  @Autowired
  private CsrbProductRepository csrbProductRepository;

  @Autowired
  private Dict097Tbl1Repository  dict097Tbl1Repository;

  @Autowired
  private CurrentOperDaysRepository currentOperDaysRepository;

  @MockitoBean
  private SingleMessageServletWebAdditionalParamResolver additionalParamResolver;

  @BeforeEach
  void before() {

    blockingController = new BlockingController(blockingServiceFacade, additionalParamResolver);

    productInstanceBlockRepository.deleteAll();
    registersValueRepository.deleteAll();
    registerRepository.deleteAll();
    jooqProductInstanceBlockFlagsRepository.deleteAll();
    productInstanceRepository.deleteAll();
    csrbProductRepository.deleteAll();
    currentOperDaysRepository.deleteAll();
  }

  @Test
  void createArrest() throws IOException {
    ArrestRequestDto arrestRequestDataDto =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/ArrestRequestDto.json"), ArrestRequestDto.class);

    executeBlockingTest(
        (a, m, c) ->
            blockingController.createArrest(arrestRequestDataDto, "test", "test"),
        arrestRequestDataDto,
        UUID.fromString(arrestRequestDataDto.getData().getId()),
        arrestRequestDataDto.getData().getProductInstanceBlock().getAmount().getValue()
    );
  }

  @Test
  void createTechArrest() throws IOException {
    TechArrestRequestDto techArrestRequestDto =
        mapper.readValue(new File("src/test/resources/data/BlockingTest/TechArrestRequestDto.json"), TechArrestRequestDto.class);

    executeBlockingTest(
        (a, m, c) ->
            blockingController.createTechArrest(techArrestRequestDto, "test", "test"),
        techArrestRequestDto,
        UUID.fromString(techArrestRequestDto.getData().getId()),
        techArrestRequestDto.getData().getProductInstanceBlock().getAmount().getValue()
    );
  }

  @Test
  @DisplayName("Проверка валидации JSON на входе через интеграцию")
  void createArrestInvalidParameter() throws IOException {
    HttpHeaders headers = new HttpHeaders();
    headers.add("x-mdm-id", "test-mdm-id");
    headers.add("x-call-id", "test-call-id");

    ArrestRequestDto arrestRequestDataDto =
            mapper.readValue(new File("src/test/resources/data/BlockingTest/ArrestRequestDto.json"),
                    ArrestRequestDto.class);
    arrestRequestDataDto.getData().setSystem(null);
    ResponseEntity<String> responseDto = restTemplate.postForEntity("/blocking/createArrest",
            new HttpEntity<>(arrestRequestDataDto, headers), String.class);

    JsonNode responseJson = mapper.readTree(responseDto.getBody());
    assertTrue(responseJson.has("status"), "Ответ должен содержать поле 'status'");
    JsonNode status = responseJson.get("status");

    String errorMessage = status.get("message").asText();
    assertTrue(errorMessage.startsWith("Не пройден форматно-логический контроль (ФЛК): Поле [data.system]:"),
            "Сообщение ошибки должно начинаться с корректного префикса ФЛК");

    assertEquals("800", status.get("bcode").asText(), "Код ошибки не совпадает");

  }

  @Test
  @DisplayName("Проверка валидации JSON на входе через интеграцию Cancel")
  void cancelArrestInvalidParameter() throws IOException {
    HttpHeaders headers = new HttpHeaders();
    headers.add("x-mdm-id", "test-mdm-id");
    headers.add("x-call-id", "test-call-id");

    CancelRequestDto cancelRequestDto =
            mapper.readValue(new File("src/test/resources/data/BlockingTest/CancelRequestDto.json"),
                    CancelRequestDto.class);
    cancelRequestDto.getData().getProductInstanceBlock().setSystem("");
    ResponseEntity<String> responseDto = restTemplate.postForEntity("/blocking/cancel",
            new HttpEntity<>(cancelRequestDto, headers), String.class);

    JsonNode responseJson = mapper.readTree(responseDto.getBody());
    assertTrue(responseJson.has("status"), "Ответ должен содержать поле 'status'");
    JsonNode status = responseJson.get("status");

    String errorMessage = status.get("message").asText();
    assertTrue(errorMessage.startsWith("Не пройден форматно-логический контроль (ФЛК): Поле [data.productInstanceBlock.system]:"),
            "Сообщение ошибки должно начинаться с корректного префикса ФЛК");

    assertEquals("800", status.get("bcode").asText(), "Код ошибки не совпадает");

  }

  public <T extends BaseRequestDto<?>> void executeBlockingTest(
      BlockingOperation<T> blockingOperation,
      T requestDto, UUID id, BigDecimal amountBlock) {

    Assert.assertThrows("Экземпляр продукта не найден.",
        PpsaBusinessException.class, () -> blockingOperation.execute(requestDto, "test", "test"));
    Dict097Tbl1Entity dict097Tbl1Entity1 = DICT_097.get();
    dict097Tbl1Entity1.setValue(ProductInstanceBlockType.ARREST_ID.name());
    Dict097Tbl1Entity dict097Tbl1Entity2 = DICT_097.get();
    dict097Tbl1Entity2.setValue(BlockType.TECHARREST_ID_1.name());
    dict097Tbl1Repository.saveAll(List.of(dict097Tbl1Entity1, dict097Tbl1Entity2));
    ProductInstanceEntity productInstanceEntity = PRODUCT_INSTANCE_ENTITY.get();
    productInstanceEntity.setId(id);
    productInstanceEntity.setStatus(InstanceStatus.CLOSED);
    productInstanceRepository.save(productInstanceEntity);
    Assert.assertThrows("Для экземпляра продукта не найдена запись в таблице product_instance_flags",
        PpsaBusinessException.class, () -> blockingOperation.execute(requestDto, "test", "test"));
    ProductInstanceFlagsEntity flagsEntity = PRODUCT_INSTANCE_FLAGS_ENTITY.get();
    flagsEntity.setProductInstanceId(id);
    jooqProductInstanceBlockFlagsRepository.save(flagsEntity);
    Assert.assertThrows("Неверный статус ЭП.",
        PpsaBusinessException.class, () -> blockingOperation.execute(requestDto, "test", "test"));
    productInstanceEntity.setStatus(InstanceStatus.ACTIVATED);
    productInstanceRepository.update(productInstanceEntity);
    RegistersEntity registersEntity = REGISTERS_ENTITY.get();
    registersEntity.setProductInstanceId(productInstanceEntity.getId());
    registersEntity.setMainRegisterId(null);
    registerRepository.save(registersEntity);

    RegisterValuesEntity registerValuesEntity = REGISTER_VALUES_ENTITY.get();
    registerValuesEntity.setProductInstanceId(productInstanceEntity.getId());
    registerValuesEntity.setBusinessDay(LocalDate.now().minusDays(1));
    registerValuesEntity.setRegisterId(registersEntity.getId());
    registerValuesEntity.setType(BalanceTypeValues.CURRENT);
    registerValuesEntity.setId(UUID.randomUUID());
    registerValuesEntity.setEntityVersion(1);
    registerValuesEntity.setCalculationTime(Instant.now());
    registersValueRepository.save(registerValuesEntity);

    DictCurrenciesEntity dictCurrenciesEntity = DICT_CURRENCIES_ENTITY.get();
    dictCurrenciesEntity.setId(registersEntity.getDictCurrency());
    dictCurrenciesEntity.setIsoLat3("RUB");
    dictCurrenciesRepository.save(dictCurrenciesEntity);

    DictGsRegtypesEntity dictGsRegtypesEntity = DICT_GS_REGTYPES_ENTITY.get();
    dictGsRegtypesEntity.setId(registersEntity.getDictGsRegtypes());
    dictGsRegtypesRepository.save(dictGsRegtypesEntity);

    DictBranchesEntity dictBranchesEntity = DICT_BRANCHES_ENTITY.get();
    dictBranchesEntity.setId(productInstanceEntity.getDictBranches());
    dictBranchesRepository.save(dictBranchesEntity);

    CsrbProductEntity csrbProductEntity = CSRB_PRODUCT_ENTITY.get();
    csrbProductEntity.setProductId(productInstanceEntity.getProductId());
    csrbProductEntity.setCode("milm");
    csrbProductRepository.save(csrbProductEntity);

    Integer productEtagBefore = productInstanceEntity.getEtag();
    Integer registerEtagBefore = registersEntity.getEtag();
    CurrentOperDaysEntity currentOperDaysEntity = new CurrentOperDaysEntity();
    currentOperDaysEntity.setId(UUID.randomUUID());
    currentOperDaysEntity.setOperDay(LocalDate.now());
    currentOperDaysEntity.setDictBranchId(productInstanceEntity.getDictBranches());
    currentOperDaysEntity.setDictBranchValue(dictBranchesEntity.getValue());
    currentOperDaysRepository.save(currentOperDaysEntity);

    BaseResponseDto<BlockingResponseDto> response = blockingOperation.execute(requestDto, "test", "test");
    Assertions.assertNotNull(response);

    ProductInstanceEntity productAfter = productInstanceRepository.findById(productInstanceEntity.getId()).orElseThrow();
    RegistersEntity registerAfter = registerRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(productInstanceEntity.getId(), true);
    Assertions.assertEquals(productEtagBefore + 1, productAfter.getEtag());
    Assertions.assertEquals(registerEtagBefore + 1, registerAfter.getEtag());

    ProductInstanceBlocksEntity blocksEntity = productInstanceBlockRepository.findAll().get(0);
    Assertions.assertEquals(blocksEntity.getBlockAmount(), amountBlock);

    RegistersEntity subRegister = registerRepository.findByProductInstanceIdAndIsMainIsTrueOrFalseAndEndDateIsNull(productInstanceEntity.getId(), false);
    Assertions.assertNotNull(subRegister);
    Assertions.assertEquals(subRegister.getMainRegisterId(), registersEntity.getId());

    AvailableBalanceDto.AvailableBalanceDtoBuilder builder = AvailableBalanceDto.builder();
    AvailableBalanceDto balanceDto = builder.productInstanceId(productInstanceEntity.getId()).build();
    BigDecimal amount = calcBalanceAvailableService.calcBalanceAvailable(balanceDto);

    RegisterValuesEntity registerValuesAvailable = registersValueRepository.findByRegisterIdAndBusinessDayNow(registersEntity.getId(), BalanceTypeValues.AVAILABLE);
    Assertions.assertNotNull(registerValuesAvailable);
    Assertions.assertEquals(registerValuesAvailable.getValue(), amount.setScale(2, BigDecimal.ROUND_HALF_UP));

    RegisterValuesEntity subRegisterValuesEntity = registersValueRepository.findByRegisterIdAndBusinessDayNow(subRegister.getId(), BalanceTypeValues.AVAILABLE);
    ProductInstanceFlagsEntity flags = jooqProductInstanceBlockFlagsRepository.findByProduct(productInstanceEntity.getId());
    Assertions.assertNotNull(subRegisterValuesEntity);
    Assertions.assertEquals(subRegisterValuesEntity.getValue(), flags.getHeldBalance());
    Assertions.assertEquals(flagsEntity.getHasBlock() + 1, flags.getHasBlock());
  }
}
