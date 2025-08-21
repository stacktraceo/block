// CHECKSTYLE:OFF
package ru.vtb.rtls.ppsa.block.service.api.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;
import ru.vtb.ppsa.block.BaseResponse;
import ru.vtb.ppsa.block.api.BlockingApi;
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
import ru.vtb.rtls.common.audit.annotation.SingleMessageAudit;
import ru.vtb.rtls.common.audit.resolver.SingleMessageServletWebAdditionalParamResolver;
import ru.vtb.rtls.ppsa.block.service.api.service.BlockingServiceFacade;
import ru.vtb.rtls.ppsa.observability.metrics.infrastructure.annotation.Metric;
import ru.vtb.rtls.ppsa.observability.metrics.infrastructure.processor.ControllerMetricProcessor;

import static ru.vtb.rtls.ppsa.block.service.api.utils.AuditAdditionalParamsConstants.MDM_ID;
import static ru.vtb.rtls.ppsa.block.service.api.utils.AuditAdditionalParamsConstants.PROD_INST_ID;


@RestController
@RequiredArgsConstructor
public class BlockingController implements BlockingApi {

  private final BlockingServiceFacade blockingServiceFacade;
  private final SingleMessageServletWebAdditionalParamResolver additionalParamResolver;

  @Override
  @Metric(processor = ControllerMetricProcessor.class)
  @SingleMessageAudit("PPSA_BLOCK_CANCEL")
  public BaseResponse<CancelResp> cancel(String xCallId,
                                         String xMdmId,
                                         CancelReq cancelReq) {
    String prodInstId = cancelReq.getData().getId();
    putAuditParams(xMdmId, prodInstId);
    return BaseResponse.success(blockingServiceFacade.cancel(cancelReq), xCallId);
  }

  @Override
  @Metric(processor = ControllerMetricProcessor.class)
  @SingleMessageAudit("PPSA_BLOCK_CHANGE")
  public BaseResponse<ChangeResp> change(String xCallId,
                                         String xMdmId,
                                         ChangeReq changeReq) {
    String prodInstId = changeReq.getData().getId();
    putAuditParams(xMdmId, prodInstId);
    return BaseResponse.success(blockingServiceFacade.change(changeReq), xCallId);
  }

  @Override
  @Metric(processor = ControllerMetricProcessor.class)
  @SingleMessageAudit("PPSA_BLOCK_CREATE_ARREST")
  public BaseResponse<CreateArrestResp> createArrest(String xCallId,
                                                     String xMdmId,
                                                     CreateArrestReq createArrestReq) {
    String prodInstId = createArrestReq.getData().getId();
    putAuditParams(xMdmId, prodInstId);
    return BaseResponse.success(blockingServiceFacade.createArrest(createArrestReq), xCallId);
  }

  @Override
  @Metric(processor = ControllerMetricProcessor.class)
  @SingleMessageAudit("PPSA_BLOCK_CREATE_DB")
  public BaseResponse<CreateDbArrestResp> createDb(String xCallId,
                                                   String xMdmId,
                                                   CreateDbArrestReq createDbArrestReq) {
    String prodInstId = createDbArrestReq.getData().getId();
    putAuditParams(xMdmId, prodInstId);
    return BaseResponse.success(blockingServiceFacade.createDb(createDbArrestReq), xCallId);
  }

  @Override
  @Metric(processor = ControllerMetricProcessor.class)
  @SingleMessageAudit("PPSA_BLOCK_CREATE_TECHARREST")
  public BaseResponse<CreateTechArrestResp> createTechArrest(String xCallId,
                                                             String xMdmId,
                                                             CreateTechArrestReq createTechArrestReq) {
    String prodInstId = createTechArrestReq.getData().getId();
    putAuditParams(xMdmId, prodInstId);
    return BaseResponse.success(blockingServiceFacade.createTechArrest(createTechArrestReq), xCallId);
  }

  @Override
  @Metric(processor = ControllerMetricProcessor.class)
  @SingleMessageAudit("PPSA_BLOCK_CREATE_SUSPENSION")
  public BaseResponse<SuspensionCourtBankruptResp> suspension(String xCallId,
                                                              String xMdmId,
                                                              SuspensionReq suspensionReq) {
    String prodInstId = suspensionReq.getData().getId();
    putAuditParams(xMdmId, prodInstId);
    return BaseResponse.success(blockingServiceFacade.suspension(suspensionReq), xCallId);
  }

  @Override
  @Metric(processor = ControllerMetricProcessor.class)
  @SingleMessageAudit("PPSA_BLOCK_CREATE_COURT")
  public BaseResponse<SuspensionCourtBankruptResp> court(String xCallId,
                                                         String xMdmId,
                                                         CourtReq courtReq) {
    String prodInstId = courtReq.getData().getId();
    putAuditParams(xMdmId, prodInstId);
    return BaseResponse.success(blockingServiceFacade.court(courtReq), xCallId);
  }

  @Override
  @Metric(processor = ControllerMetricProcessor.class)
  @SingleMessageAudit("PPSA_BLOCK_CREATE_BANKRUPT")
  public BaseResponse<SuspensionCourtBankruptResp> bankrupt(String xCallId,
                                                            String xMdmId,
                                                            BankruptReq bankruptReq) {
    String prodInstId = bankruptReq.getData().getId();
    putAuditParams(xMdmId, prodInstId);
    return BaseResponse.success(blockingServiceFacade.bankrupt(bankruptReq), xCallId);
  }

  private void putAuditParams(String mdmId, String prodInstId) {
    additionalParamResolver.resolveAdditionalParam().put(MDM_ID, mdmId);
    additionalParamResolver.resolveAdditionalParam().put(PROD_INST_ID, prodInstId);
  }
}
