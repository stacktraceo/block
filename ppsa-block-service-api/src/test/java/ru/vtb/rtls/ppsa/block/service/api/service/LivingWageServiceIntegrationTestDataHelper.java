package ru.vtb.rtls.ppsa.block.service.api.service;

import org.springframework.stereotype.Component;
import ru.vtb.ppsa.block.model.dto.livingwage.ProductOwnerDto;
import ru.vtb.ppsa.block.model.dto.livingwage.cancel.CancelRequestDataDto;
import ru.vtb.ppsa.block.model.dto.livingwage.create.CreateRequestDataDto;
import ru.vtb.ppsa.block.model.dto.livingwage.create.ProductInstanceBlockDto;
import ru.vtb.rtls.ppsa.block.service.api.configuration.BaseIntegrationDataHelper;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class LivingWageServiceIntegrationTestDataHelper extends BaseIntegrationDataHelper {

    public CreateRequestDataDto createRequestDataDtoCreateLwTest() {
        ProductInstanceBlockDto productInstanceBlock = new ProductInstanceBlockDto();
        productInstanceBlock.setLwBase(new BigDecimal("4000.00"));
        ProductOwnerDto productOwner = new ProductOwnerDto();
        productOwner.setId(UUID.randomUUID().toString());
        productOwner.setSystem("CSPC");
        CreateRequestDataDto requestDto = new CreateRequestDataDto();
        requestDto.setId(PRODUCT_INSTANCE_ID.toString());
        requestDto.setProductInstanceBlock(productInstanceBlock);
        requestDto.setProductOwner(productOwner);
        requestDto.setSystem("PPSA");
        return requestDto;
    }

    public CancelRequestDataDto createRequestDataDtoCancelLwTest() {
        ProductOwnerDto productOwner = new ProductOwnerDto();
        productOwner.setId(UUID.randomUUID().toString());
        productOwner.setSystem("CSPC");
        CancelRequestDataDto requestDto = new CancelRequestDataDto();
        requestDto.setId(PRODUCT_INSTANCE_ID.toString());
        requestDto.setProductOwner(productOwner);
        requestDto.setSystem("PPSA");
        return requestDto;
    }

}
