// CHECKSTYLE:OFF
package ru.vtb.rtls.ppsa.block.service.api.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;
import ru.vtb.ppsa.block.BaseResponse;
import ru.vtb.ppsa.block.model.dto.blocking.request.arrest.ArrestRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.cancel.CancelRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.change.ChangeReqDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.db.CreateDbRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.suspension.BankruptDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.suspension.CourtDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.suspension.SuspensionDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.techarrest.TechArrestRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.BlockingResponseDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.db.CreateDbResponseDto;
import ru.vtb.ppsa.block.resource.BlockingResource;
import ru.vtb.rtls.ppsa.block.service.api.service.BlockingServiceFacade;
import ru.vtb.rtls.ppsa.observability.audit.annotation.SingleMessageAudit;
import ru.vtb.rtls.ppsa.observability.audit.resolver.SingleMessageServletWebAdditionalParamResolver;
import ru.vtb.rtls.ppsa.observability.metrics.infrastructure.annotation.Metric;
import ru.vtb.rtls.ppsa.observability.metrics.infrastructure.processor.ControllerMetricProcessor;

import static ru.vtb.rtls.ppsa.block.service.api.utils.AuditAdditionalParamsConstants.MDM_ID;
import static ru.vtb.rtls.ppsa.block.service.api.utils.AuditAdditionalParamsConstants.PROD_INST_ID;


@RestController
@RequiredArgsConstructor
public class BlockingController implements BlockingResource {

  private final BlockingServiceFacade blockingServiceFacade;
  private final SingleMessageServletWebAdditionalParamResolver additionalParamResolver;

  @Override
  @Metric(processor = ControllerMetricProcessor.class)
  @SingleMessageAudit("PPSA_BLOCK_CREATE_ARREST")
  public BaseResponse<BlockingResponseDto> createArrest(ArrestRequestDto arrestRequestDataDto, String mdmId, String xCallId) {
    String prodInstId = arrestRequestDataDto.getData().getId();
    putAuditParams(mdmId, prodInstId);
    return BaseResponse.success(blockingServiceFacade.createArrest(arrestRequestDataDto), xCallId);
  }

  @Override
  @Metric(processor = ControllerMetricProcessor.class)
  @SingleMessageAudit("PPSA_BLOCK_CREATE_TECHARREST")
  public BaseResponse<BlockingResponseDto> createTechArrest(TechArrestRequestDto techArrestRequestDto, String mdmId, String xCallId) {
    String prodInstId = techArrestRequestDto.getData().getId();
    putAuditParams(mdmId, prodInstId);
    return BaseResponse.success(blockingServiceFacade.createTechArrest(techArrestRequestDto), xCallId);
  }

  @Override
  @Metric(processor = ControllerMetricProcessor.class)
  @SingleMessageAudit("PPSA_BLOCK_CREATE_SUSPENSION")
  public BaseResponse<BlockingResponseDto> createSuspension(SuspensionDto suspensionCourtBankruptDto, String mdmId, String xCallId) {
    String prodInstId = suspensionCourtBankruptDto.getData().getId();
    putAuditParams(mdmId, prodInstId);
    return BaseResponse.success(blockingServiceFacade.suspension(suspensionCourtBankruptDto), xCallId);
  }

  @Override
  @Metric(processor = ControllerMetricProcessor.class)
  @SingleMessageAudit("PPSA_BLOCK_CREATE_COURT")
  public BaseResponse<BlockingResponseDto> createCourt(CourtDto suspensionCourtBankruptDto, String mdmId, String xCallId) {
    String prodInstId = suspensionCourtBankruptDto.getData().getId();
    putAuditParams(mdmId, prodInstId);
    return BaseResponse.success(blockingServiceFacade.court(suspensionCourtBankruptDto), xCallId);
  }

  @Override
  @Metric(processor = ControllerMetricProcessor.class)
  @SingleMessageAudit("PPSA_BLOCK_CREATE_BANKRUPT")
  public BaseResponse<BlockingResponseDto> createBankrupt(BankruptDto suspensionCourtBankruptDto, String mdmId, String xCallId) {
    String prodInstId = suspensionCourtBankruptDto.getData().getId();
    putAuditParams(mdmId, prodInstId);
    return BaseResponse.success(blockingServiceFacade.bankrupt(suspensionCourtBankruptDto), xCallId);
  }

  @Override
  @Metric(processor = ControllerMetricProcessor.class)
  @SingleMessageAudit("PPSA_BLOCK_CHANGE")
  public BaseResponse<BlockingResponseDto> change(ChangeReqDto changeReqDto, String mdmId, String xCallId) {
    String prodInstId = changeReqDto.getData().getId();
    putAuditParams(mdmId, prodInstId);
    return BaseResponse.success(blockingServiceFacade.change(changeReqDto), xCallId);
  }

  @Override
  @Metric(processor = ControllerMetricProcessor.class)
  @SingleMessageAudit("PPSA_BLOCK_CANCEL")
  public BaseResponse<BlockingResponseDto> cancel(CancelRequestDto changeRequestDto, String mdmId, String xCallId) {
    String prodInstId = changeRequestDto.getData().getId();
    putAuditParams(mdmId, prodInstId);
    return BaseResponse.success(blockingServiceFacade.cancel(changeRequestDto), xCallId);
  }

  @Override
  @Metric(processor = ControllerMetricProcessor.class)
  @SingleMessageAudit("PPSA_BLOCK_CREATE_DB")
  public BaseResponse<CreateDbResponseDto> createDb(CreateDbRequestDto requestDto, String mdmId, String xCallId) {
    String prodInstId = requestDto.getData().getId();
    putAuditParams(mdmId, prodInstId);
    return BaseResponse.success(blockingServiceFacade.createDb(requestDto), xCallId);
  }

  private void putAuditParams(String mdmId, String prodInstId) {
    additionalParamResolver.resolveAdditionalParam().put(MDM_ID, mdmId);
    additionalParamResolver.resolveAdditionalParam().put(PROD_INST_ID, prodInstId);
  }
}
