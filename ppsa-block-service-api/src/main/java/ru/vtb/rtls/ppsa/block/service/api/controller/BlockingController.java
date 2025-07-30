// CHECKSTYLE:OFF
package ru.vtb.rtls.ppsa.block.service.api.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;
import ru.vtb.ppsa.block.BaseResponse;
import ru.vtb.ppsa.block.api.BlockingApi;
import ru.vtb.ppsa.block.api.rest.model.CancelReq;
import ru.vtb.ppsa.block.api.rest.model.CancelResp;
import ru.vtb.ppsa.block.api.rest.model.ChangeReq;
import ru.vtb.ppsa.block.api.rest.model.ChangeResp;
import ru.vtb.ppsa.block.api.rest.model.CreateArrestReq;
import ru.vtb.ppsa.block.api.rest.model.CreateArrestResp;
import ru.vtb.ppsa.block.api.rest.model.CreateDbArrestReq;
import ru.vtb.ppsa.block.api.rest.model.CreateDbArrestResp;
import ru.vtb.ppsa.block.api.rest.model.CreateTechArrestReq;
import ru.vtb.ppsa.block.api.rest.model.CreateTechArrestResp;
import ru.vtb.rtls.common.audit.annotation.SingleMessageAudit;
import ru.vtb.rtls.common.audit.resolver.SingleMessageServletWebAdditionalParamResolver;
import ru.vtb.rtls.ppsa.block.service.api.service.BlockingServiceFacade;

import static ru.vtb.rtls.ppsa.block.service.api.utils.AuditAdditionalParamsConstants.MDM_ID;
import static ru.vtb.rtls.ppsa.block.service.api.utils.AuditAdditionalParamsConstants.PROD_INST_ID;


@RestController
@RequiredArgsConstructor
public class BlockingController implements BlockingApi {

  private final BlockingServiceFacade blockingServiceFacade;
  private final SingleMessageServletWebAdditionalParamResolver additionalParamResolver;

  @Override
  @SingleMessageAudit("PPSA_PRODUCT_COMMON_CANCEL")
  public BaseResponse<CancelResp> cancel(String xMessageId,
                                         String xCallId,
                                         String xInitiatorService,
                                         String xInitiatorHost,
                                         String xMdmId,
                                         CancelReq cancelReq,
                                         String xB3Traceid,
                                         String xLocalUser,
                                         String xLocalSystem,
                                         String xUserSessionId) {
    additionalParamResolver.resolveAdditionalParam().put(MDM_ID, xMdmId);
    additionalParamResolver.resolveAdditionalParam().put(PROD_INST_ID, cancelReq.getData().getId());
    return BaseResponse.success(blockingServiceFacade.cancel(cancelReq), null);
  }

  @Override
  @SingleMessageAudit("PPSA_PRODUCT_COMMON_CHANGE")
  public BaseResponse<ChangeResp> change(String xMessageId,
                                         String xCallId,
                                         String xInitiatorService,
                                         String xInitiatorHost,
                                         String xMdmId,
                                         ChangeReq changeReq,
                                         String xB3Traceid,
                                         String xLocalUser,
                                         String xLocalSystem,
                                         String xUserSessionId) {
    additionalParamResolver.resolveAdditionalParam().put(MDM_ID, xMdmId);
    additionalParamResolver.resolveAdditionalParam().put(PROD_INST_ID, changeReq.getData().getId());
    return BaseResponse.success(blockingServiceFacade.change(changeReq), null);
  }

  @Override
  @SingleMessageAudit("PPSA_PRODUCT_COMMON_CREATE_TECHARREST")
  public BaseResponse<CreateArrestResp> createArrest(String xMessageId,
                                                     String xCallId,
                                                     String xInitiatorService,
                                                     String xInitiatorHost,
                                                     String xMdmId,
                                                     CreateArrestReq createArrestReq,
                                                     String xB3Traceid,
                                                     String xLocalUser,
                                                     String xLocalSystem,
                                                     String xUserSessionId) {
    additionalParamResolver.resolveAdditionalParam().put(MDM_ID, xMdmId);
    additionalParamResolver.resolveAdditionalParam().put(PROD_INST_ID, createArrestReq.getData().getId());
    return BaseResponse.success(blockingServiceFacade.createArrest(createArrestReq), null);
  }

  @Override
  @SingleMessageAudit("PPSA_PRODUCT_COMMON_CREATE_DB")
  public BaseResponse<CreateDbArrestResp> createDb(String xMessageId,
                                                         String xCallId,
                                                         String xInitiatorService,
                                                         String xInitiatorHost,
                                                         String xMdmId,
                                                         CreateDbArrestReq createDbArrestReq,
                                                         String xB3Traceid,
                                                         String xLocalUser,
                                                         String xLocalSystem,
                                                         String xUserSessionId) {

    additionalParamResolver.resolveAdditionalParam().put(MDM_ID, xMdmId);
    additionalParamResolver.resolveAdditionalParam().put(PROD_INST_ID, createDbArrestReq.getData().getId());
    return BaseResponse.success(blockingServiceFacade.createDb(createDbArrestReq), null);
  }

  @Override
  @SingleMessageAudit("PPSA_PRODUCT_COMMON_CREATE_SUSPENSION")
  public BaseResponse<CreateTechArrestResp> createTechArrest(String xMessageId,
                                                             String xCallId,
                                                             String xInitiatorService,
                                                             String xInitiatorHost,
                                                             String xMdmId,
                                                             CreateTechArrestReq createTechArrestReq,
                                                             String xB3Traceid,
                                                             String xLocalUser,
                                                             String xLocalSystem,
                                                             String xUserSessionId) {
    additionalParamResolver.resolveAdditionalParam().put(MDM_ID, xMdmId);
    additionalParamResolver.resolveAdditionalParam().put(PROD_INST_ID, createTechArrestReq.getData().getId());
    return BaseResponse.success(blockingServiceFacade.createTechArrest(createTechArrestReq), null);
  }
}
