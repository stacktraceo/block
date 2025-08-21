package ru.vtb.rtls.ppsa.block.service.api.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.vtb.ppsa.block.api.rest.model.BankruptReq;
import ru.vtb.ppsa.block.api.rest.model.CancelReq;
import ru.vtb.ppsa.block.api.rest.model.CancelResp;
import ru.vtb.ppsa.block.api.rest.model.ChangeReq;
import ru.vtb.ppsa.block.api.rest.model.ChangeResp;
import ru.vtb.ppsa.block.api.rest.model.CourtReq;
import ru.vtb.ppsa.block.api.rest.model.CreateArrestReq;
import ru.vtb.ppsa.block.api.rest.model.CreateArrestResp;
import ru.vtb.ppsa.block.api.rest.model.CreateDbArrestReq;
import ru.vtb.ppsa.block.api.rest.model.CreateDbArrestResp;
import ru.vtb.ppsa.block.api.rest.model.CreateTechArrestReq;
import ru.vtb.ppsa.block.api.rest.model.CreateTechArrestResp;
import ru.vtb.ppsa.block.api.rest.model.SuspensionCourtBankruptResp;
import ru.vtb.ppsa.block.api.rest.model.SuspensionReq;
import ru.vtb.rtls.ppsa.block.service.api.dto.BlockingResultsDto;

@RequiredArgsConstructor
@Service
public class BlockingServiceFacade {

  private final BlockingProcessingService blockingProcessingService;

  public CreateArrestResp createArrest(CreateArrestReq createArrestReq) {
    BlockingResultsDto<CreateArrestResp> result = blockingProcessingService.createArrest(createArrestReq);
    // TODO: Стриминг ProductInstanceEntity productInstance = result.getProductInstance();
    return result.getResponseData();
  }

  public CreateDbArrestResp createDb(CreateDbArrestReq createDbArrestReq) {
    BlockingResultsDto<CreateDbArrestResp> result = blockingProcessingService.createDb(createDbArrestReq);
    // TODO: Стриминг ProductInstanceEntity productInstance = result.getProductInstance();
    return result.getResponseData();
  }

  public CreateTechArrestResp createTechArrest(CreateTechArrestReq createTechArrestReq) {
    BlockingResultsDto<CreateTechArrestResp> result = blockingProcessingService.createTechArrest(createTechArrestReq);
    // TODO: Стриминг ProductInstanceEntity productInstance = result.getProductInstance();
    return result.getResponseData();
  }

  public CancelResp cancel(CancelReq cancelReq) {
    BlockingResultsDto<CancelResp> result = blockingProcessingService.cancel(cancelReq);
    // TODO: Стриминг ProductInstanceEntity productInstance = result.getProductInstance();
    return result.getResponseData();
  }

  public ChangeResp change(ChangeReq changeReq) {
    BlockingResultsDto<ChangeResp> result = blockingProcessingService.change(changeReq);
    // TODO: Стриминг ProductInstanceEntity productInstance = result.getProductInstance();
    return result.getResponseData();
  }

  public SuspensionCourtBankruptResp court(CourtReq courtReq) {
    BlockingResultsDto<SuspensionCourtBankruptResp> result = blockingProcessingService.court(courtReq);
    // TODO: Стриминг ProductInstanceEntity productInstance = result.getProductInstance();
    return result.getResponseData();
  }

  public SuspensionCourtBankruptResp suspension(SuspensionReq suspensionReq) {
    BlockingResultsDto<SuspensionCourtBankruptResp> result = blockingProcessingService.suspension(suspensionReq);
    // TODO: Стриминг ProductInstanceEntity productInstance = result.getProductInstance();
    return result.getResponseData();
  }

  public SuspensionCourtBankruptResp bankrupt(BankruptReq bankruptReq) {
    BlockingResultsDto<SuspensionCourtBankruptResp> result = blockingProcessingService.bankrupt(bankruptReq);
    // TODO: Стриминг ProductInstanceEntity productInstance = result.getProductInstance();
    return result.getResponseData();
  }
}
