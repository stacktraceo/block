package ru.vtb.rtls.ppsa.block.service.api.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import ru.vtb.ppsa.block.model.dto.livingwage.cancel.CancelRequestDataDto;
import ru.vtb.ppsa.block.model.dto.livingwage.create.CreateRequestDataDto;
import ru.vtb.ppsa.block.model.dto.livingwage.recalculation.ConditionRecalculationDto;
import ru.vtb.rtls.ppsa.block.service.api.configuration.BaseApplicationTest;
import ru.vtb.rtls.ppsa.block.service.api.repository.ProductInstanceConditionsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.projection.ProductInstanceConditionProjection;
import ru.vtb.rtls.ppsa.dbmodel.enums.ConditionStatus;
import ru.vtb.rtls.ppsa.dbmodel.enums.ConditionType;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class LivingWageServiceIntegrationTest extends BaseApplicationTest {

    @Autowired
    private ProductInstanceConditionsRepository conditionsRepository;

    @Autowired
    private LivingWageService livingWageService;

    @Autowired
    private LivingWageServiceIntegrationTestDataHelper dataHelper;

    @Autowired
    private JooqProductInstanceRepository productInstanceRepository;

    @BeforeEach
    public void setUp() {
        dataHelper.setUpDicts();
    }

    @AfterEach
    public void tearDown() {
        dataHelper.clearData();
    }

    @Test
    @DisplayName("Проверка createLw")
    void createLwTest() {
        CreateRequestDataDto requestDto = dataHelper.createRequestDataDtoCreateLwTest();
        int countCondition = conditionsRepository.countByProductAndConditionType(dataHelper.PRODUCT_INSTANCE_ID, ConditionType.LWBASE);
        assertEquals(countCondition, 0);
        UUID messageId = UUID.randomUUID();
        String mdmId = "123456";
        livingWageService.createLw(requestDto, messageId, mdmId);
        countCondition = conditionsRepository.countByProductAndConditionType(dataHelper.PRODUCT_INSTANCE_ID, ConditionType.LWBASE);
        assertEquals(countCondition, 1);
        Optional<ProductInstanceEntity> productInstanceEntity = productInstanceRepository.findById(dataHelper.PRODUCT_INSTANCE_ID);
        assertEquals(productInstanceEntity.get().getEtag(),2);
    }

    @Test
    @DisplayName("Проверка cancelLwTest")
    void cancelLwTest() {
        UUID messageId = UUID.randomUUID();
        String mdmId = "123456";

        dataHelper.createConditions(dataHelper.PRODUCT_INSTANCE_ID,new BigDecimal("500.00"), messageId, ConditionStatus.EXECUTED);
        int countCondition = conditionsRepository.countByProductAndConditionType(dataHelper.PRODUCT_INSTANCE_ID, ConditionType.LWBASE);
        assertEquals(countCondition, 1);

        CancelRequestDataDto requestDtoCancel = dataHelper.createRequestDataDtoCancelLwTest();
        UUID messageIdCancel = UUID.randomUUID();
        livingWageService.cancelLw(requestDtoCancel, messageIdCancel, mdmId);
        countCondition = conditionsRepository.countByProductAndConditionType(dataHelper.PRODUCT_INSTANCE_ID, ConditionType.LWBASE);
        assertEquals(countCondition, 0);
        Optional<ProductInstanceEntity> productInstanceEntity = productInstanceRepository.findById(dataHelper.PRODUCT_INSTANCE_ID);
        assertEquals(productInstanceEntity.get().getEtag(),2);
    }

    @Test
    @DisplayName("Проверка recalculationsTest")
    void recalculationsTest() {

        UUID messageId = UUID.randomUUID();

        dataHelper.createConditions(dataHelper.PRODUCT_INSTANCE_ID,new BigDecimal("500.00"), messageId, ConditionStatus.CREATED);
        int countCondition = conditionsRepository.countByProductAndConditionType(dataHelper.PRODUCT_INSTANCE_ID, ConditionType.LWBASE);

        assertEquals(countCondition, 1);

        Optional<ProductInstanceConditionProjection> productInstanceConditionProjection =
                conditionsRepository.findLastProjByProductAndConditionType(dataHelper.PRODUCT_INSTANCE_ID, ConditionType.LWBASE);
        ConditionRecalculationDto requestConditionRecalculationDto =
                new ConditionRecalculationDto(productInstanceConditionProjection.get().id()
                        ,dataHelper.PRODUCT_INSTANCE_ID);

        livingWageService.recalculations(requestConditionRecalculationDto);
        Optional<ProductInstanceEntity> productInstanceEntity = productInstanceRepository.findById(dataHelper.PRODUCT_INSTANCE_ID);
        assertEquals(productInstanceEntity.get().getEtag(),2);
    }

    @Test
    @DisplayName("Проверка monthRecalculation")
    void monthRecalculationTest() {

        UUID messageId = UUID.randomUUID();

        dataHelper.createConditions(dataHelper.PRODUCT_INSTANCE_ID,new BigDecimal("500.00"), messageId, ConditionStatus.EXECUTED);
        int countCondition = conditionsRepository.countByProductAndConditionType(dataHelper.PRODUCT_INSTANCE_ID, ConditionType.LWBASE);

        assertEquals(countCondition, 1);

        Optional<ProductInstanceConditionProjection> productInstanceConditionProjection =
                conditionsRepository.findLastProjByProductAndConditionType(dataHelper.PRODUCT_INSTANCE_ID, ConditionType.LWBASE);
        ConditionRecalculationDto requestConditionRecalculationDto =
                new ConditionRecalculationDto(productInstanceConditionProjection.get().id()
                        ,dataHelper.PRODUCT_INSTANCE_ID);
        livingWageService.monthRecalculation(requestConditionRecalculationDto);
        Optional<ProductInstanceEntity> productInstanceEntity = productInstanceRepository.findById(dataHelper.PRODUCT_INSTANCE_ID);
        assertEquals(productInstanceEntity.get().getEtag(),2);
    }

}
