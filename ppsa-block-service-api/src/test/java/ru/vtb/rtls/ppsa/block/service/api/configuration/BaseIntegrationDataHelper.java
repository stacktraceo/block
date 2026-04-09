package ru.vtb.rtls.ppsa.block.service.api.configuration;

import org.springframework.beans.factory.annotation.Autowired;
import ru.vtb.rtls.ppsa.block.service.api.repository.ProductInstanceConditionsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.*;
import ru.vtb.rtls.ppsa.dbmodel.enums.*;
import ru.vtb.rtls.ppsa.dictionary.model.generated.jooq.tables.pojos.DictCurrenciesEntity;
import ru.vtb.rtls.ppsa.dictionary.model.generated.jooq.tables.pojos.DictGsRegtypesEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

public class BaseIntegrationDataHelper {

    public UUID PRODUCT_INSTANCE_ID = UUID.randomUUID();
    UUID PRODUCT_ID = UUID.randomUUID();
    UUID DICT_BRANCHES = UUID.randomUUID();
    UUID DICT_GS_REG_TYPES= UUID.randomUUID();
    UUID DICT_CURRENCY = UUID.randomUUID();
    UUID REGISTER_ID = UUID.randomUUID();
    Instant START_DATE = LocalDateTime.of(2026, 1, 1, 0, 0).toInstant(ZoneOffset.UTC);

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
    private JoopDictGsRegTypesRepository joopDictGsRegTypesRepository;

    @Autowired
    private JooqDictCurrenciesRepository jooqDictCurrenciesRepository;

    @Autowired
    private JooqProductInstanceConditionsRepository jooqProductInstanceConditionsRepository;

    @Autowired
    private ProductInstanceConditionsRepository conditionsRepository;

    protected void createDictGsRegTypesRepository(){
        DictGsRegtypesEntity dictGsRegtypesEntity = new DictGsRegtypesEntity();
        dictGsRegtypesEntity
                .setId(DICT_GS_REG_TYPES)
                .setValue("40823_NomSchet_OpekFl")
                .setStartDate(START_DATE)
                .setInternalId(2);
        joopDictGsRegTypesRepository.save(dictGsRegtypesEntity);
    }

    protected void createDictCurrenciesRepository(){
        DictCurrenciesEntity dictCurrenciesEntity = new DictCurrenciesEntity();
        dictCurrenciesEntity
                .setId(DICT_CURRENCY)
                .setValue("643")
                .setIsoLat3("RUB")
                .setStartDate(START_DATE)
                .setInternalId(184);
        jooqDictCurrenciesRepository.save(dictCurrenciesEntity);
    }


    protected void createProductInstanceRepository() {
        ProductInstanceEntity productInstanceEntity = new ProductInstanceEntity();
        productInstanceEntity
                .setId(PRODUCT_INSTANCE_ID)
                .setEtag(1)
                .setMdmIdOwner("123456")
                .setMdmIdOwnerSystem("CSPC")
                .setStatus(InstanceStatus.ACTIVATED)
                .setProductInstanceNumber("40823082011111111111")
                .setEffectiveDate(START_DATE)
                .setProductId(PRODUCT_ID)
                .setDictBranches(DICT_BRANCHES)
                .setEtag(1);

        productInstanceRepository.save(productInstanceEntity);
    }

    protected void createRegisterRepository() {
        RegistersEntity registersEntity = new RegistersEntity();
        registersEntity
                .setId(REGISTER_ID)
                .setProductInstanceId(PRODUCT_INSTANCE_ID)
                .setStatus(RegisterStatus.ACTIVE)
                .setAccNumber("40823082011111111111")
                .setStartDate(LocalDate.of(2026, 1, 1))
                .setDictGsRegtypes(DICT_GS_REG_TYPES)
                .setDictCurrency(DICT_CURRENCY)
                .setAccGlobalId(UUID.randomUUID())
                .setEtag(1);

        registerRepository.save(registersEntity);
    }

    protected void createOperationsRepository() {
        OperationsEntity operationsEntity = new OperationsEntity();
        operationsEntity
                .setId(UUID.randomUUID())
                .setProductInstanceId(PRODUCT_INSTANCE_ID)
                .setStatus(OperationStatus.EXECUTED)
                .setRegisterId(REGISTER_ID)
                .setAtomOperId(UUID.randomUUID())
                .setBusinessDate(LocalDateTime.of(2026, 1, 21, 0, 0).toInstant(ZoneOffset.UTC))
                .setCreateDate(LocalDateTime.of(2026, 1, 21, 0, 0).toInstant(ZoneOffset.UTC))
                .setOperationDate(LocalDate.of(2026, 1, 21));

        operationsRepository.save(operationsEntity);
    }

    protected void createRegistersValueRepository() {
        RegisterValuesEntity registerValuesEntity = new RegisterValuesEntity();
        registerValuesEntity
                .setId(UUID.randomUUID())
                .setProductInstanceId(PRODUCT_INSTANCE_ID)
                .setRegisterId(REGISTER_ID)
                .setRecordStatus(RecordStatus.CREATED)
                .setBusinessDay(LocalDate.of(2026, 1, 21))
                .setCalculationTime(LocalDateTime.of(2026, 1, 21, 0, 0).toInstant(ZoneOffset.UTC));

        registersValueRepository.save(registerValuesEntity);
    }

    protected void createProductInstanceBlockRepository() {
        ProductInstanceBlocksEntity productInstanceBlocksEntity = new ProductInstanceBlocksEntity();
        productInstanceBlocksEntity
                .setId(UUID.randomUUID())
                .setProductInstanceId(PRODUCT_INSTANCE_ID)
                .setBlockType(BlockType.ARREST_ID)
                .setBlockKind("ADMINISTRATIVE")
                .setStatus("Activated")
                .setStartDate(LocalDateTime.of(2026, 2, 11, 0, 0).toInstant(ZoneOffset.UTC))
                .setSystem("CNTS_DECR")
                .setBlockAmount(BigDecimal.valueOf(500))
                .setDictCurrencyValue("RUB")
                .setFirstBlock(LocalDateTime.of(2026, 2, 11, 0, 0).toInstant(ZoneOffset.UTC));

        productInstanceBlockRepository.save(productInstanceBlocksEntity);
    }

    protected void createProductInstanceBlockFlagsRepository() {
        ProductInstanceFlagsEntity productInstanceFlagsEntity = new ProductInstanceFlagsEntity();
        productInstanceFlagsEntity
                .setId(UUID.randomUUID())
                .setProductInstanceId(PRODUCT_INSTANCE_ID)
                .setProductBalance(BigDecimal.valueOf(5000))
                .setHasBlock(0)
                .setHasLock(0)
                .setF229(true);

        jooqProductInstanceBlockFlagsRepository.save(productInstanceFlagsEntity);
    }

    public ProductInstanceConditionsEntity createConditions(UUID productInstanceId, BigDecimal amount, UUID messageId, ConditionStatus conditionStatus) {

        ProductInstanceConditionsEntity productInstanceConditionsEntity = new ProductInstanceConditionsEntity();
        productInstanceConditionsEntity
                .setId(UUID.randomUUID())
                .setProductInstanceId(productInstanceId)
                .setStatus(conditionStatus)
                .setStartDate(LocalDateTime.of(2026, 1, 21, 0, 0).toInstant(ZoneOffset.UTC))
                .setAmount(amount)
                .setType(ConditionType.LWBASE)
                .setMessageId(messageId)
                .setUpdateTime(Instant.now());
        conditionsRepository.save(productInstanceConditionsEntity);
        return productInstanceConditionsEntity;
    }

    public void setUpDicts() {
        createDictGsRegTypesRepository();
        createDictCurrenciesRepository();
        createProductInstanceRepository();
        createRegisterRepository();
        createOperationsRepository();
        createRegistersValueRepository();
        createProductInstanceBlockRepository();
        createProductInstanceBlockFlagsRepository();
    }



    public void clearData() {
        jooqProductInstanceConditionsRepository.deleteAll();
        productInstanceRepository.deleteAll();
        registerRepository.deleteAll();
        operationsRepository.deleteAll();
        registersValueRepository.deleteAll();
        productInstanceBlockRepository.deleteAll();
        jooqProductInstanceBlockFlagsRepository.deleteAll();
        joopDictGsRegTypesRepository.deleteAll();
        jooqDictCurrenciesRepository.deleteAll();
    }
}
