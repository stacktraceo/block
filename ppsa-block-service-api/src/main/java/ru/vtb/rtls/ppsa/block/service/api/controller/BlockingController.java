// CHECKSTYLE:OFF
package ru.vtb.rtls.ppsa.block.service.api.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;
import ru.vtb.ppsa.block.model.dto.BaseResponseDto;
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
import ru.vtb.rtls.ppsa.block.service.api.facade.BlockingServiceFacade;
import ru.vtb.rtls.ppsa.observability.audit.annotation.SingleMessageAudit;
import ru.vtb.rtls.ppsa.observability.audit.resolver.SingleMessageServletWebAdditionalParamResolver;
import ru.vtb.rtls.ppsa.observability.metrics.infrastructure.annotation.Metric;
import ru.vtb.rtls.ppsa.observability.metrics.infrastructure.processor.ControllerMetricProcessor;

import static ru.vtb.rtls.ppsa.block.service.api.metric.BlockMetricNames.BANKRUPT;
import static ru.vtb.rtls.ppsa.block.service.api.metric.BlockMetricNames.CANCEL;
import static ru.vtb.rtls.ppsa.block.service.api.metric.BlockMetricNames.CHANGE;
import static ru.vtb.rtls.ppsa.block.service.api.metric.BlockMetricNames.COURT;
import static ru.vtb.rtls.ppsa.block.service.api.metric.BlockMetricNames.CREATE_ARREST;
import static ru.vtb.rtls.ppsa.block.service.api.metric.BlockMetricNames.CREATE_DB;
import static ru.vtb.rtls.ppsa.block.service.api.metric.BlockMetricNames.CREATE_TECH_ARREST;
import static ru.vtb.rtls.ppsa.block.service.api.metric.BlockMetricNames.SUSPENSION;
import static ru.vtb.rtls.ppsa.block.service.api.utils.AuditAdditionalParamsConstants.MDM_ID;
import static ru.vtb.rtls.ppsa.block.service.api.utils.AuditAdditionalParamsConstants.PROD_INST_ID;

@RestController
@RequiredArgsConstructor
public class BlockingController implements BlockingResource {

  private final BlockingServiceFacade blockingServiceFacade;
  private final SingleMessageServletWebAdditionalParamResolver additionalParamResolver;

  @Override
  @Metric(processor = ControllerMetricProcessor.class, name = CREATE_ARREST,
      initErrorCodes = {404, 800, 901, 902, 903, 914, 1600, 1629, 1630}
  )
  @SingleMessageAudit("PPSA_BLOCK_CREATE_ARREST")
  public BaseResponseDto<BlockingResponseDto> createArrest(ArrestRequestDto arrestRequestDataDto, String mdmId, String xCallId) {
    String prodInstId = arrestRequestDataDto.getData().getId();
    putAuditParams(mdmId, prodInstId);
    return BaseResponseDto.success(blockingServiceFacade.createArrest(arrestRequestDataDto), xCallId);
  }

  @Override
  @Metric(processor = ControllerMetricProcessor.class, name = CREATE_TECH_ARREST,
      initErrorCodes = {404, 800, 901, 903, 914, 1600, 1629, 1630}
  )
  @SingleMessageAudit("PPSA_BLOCK_CREATE_TECHARREST")
  public BaseResponseDto<BlockingResponseDto> createTechArrest(TechArrestRequestDto techArrestRequestDto, String mdmId, String xCallId) {
    String prodInstId = techArrestRequestDto.getData().getId();
    putAuditParams(mdmId, prodInstId);
    return BaseResponseDto.success(blockingServiceFacade.createTechArrest(techArrestRequestDto), xCallId);
  }

  @Override
  @Metric(processor = ControllerMetricProcessor.class, name = SUSPENSION,
      initErrorCodes = {800, 901, 903, 914, 917, 1600, 1629, 1630}
  )
  @SingleMessageAudit("PPSA_BLOCK_CREATE_SUSPENSION")
  public BaseResponseDto<BlockingResponseDto> createSuspension(SuspensionDto suspensionCourtBankruptDto, String mdmId, String xCallId) {
    String prodInstId = suspensionCourtBankruptDto.getData().getId();
    putAuditParams(mdmId, prodInstId);
    return BaseResponseDto.success(blockingServiceFacade.suspension(suspensionCourtBankruptDto), xCallId);
  }

  @Override
  @Metric(processor = ControllerMetricProcessor.class, name = COURT,
      initErrorCodes = {800, 901, 903, 914, 1600, 1629, 1630}
  )
  @SingleMessageAudit("PPSA_BLOCK_CREATE_COURT")
  public BaseResponseDto<BlockingResponseDto> createCourt(CourtDto suspensionCourtBankruptDto, String mdmId, String xCallId) {
    String prodInstId = suspensionCourtBankruptDto.getData().getId();
    putAuditParams(mdmId, prodInstId);
    return BaseResponseDto.success(blockingServiceFacade.court(suspensionCourtBankruptDto), xCallId);
  }

  @Override
  @Metric(processor = ControllerMetricProcessor.class, name = BANKRUPT,
      initErrorCodes = {800, 901, 903, 914, 917, 1600, 1629, 1630}
  )
  @SingleMessageAudit("PPSA_BLOCK_CREATE_BANKRUPT")
  public BaseResponseDto<BlockingResponseDto> createBankrupt(BankruptDto suspensionCourtBankruptDto, String mdmId, String xCallId) {
    String prodInstId = suspensionCourtBankruptDto.getData().getId();
    putAuditParams(mdmId, prodInstId);
    return BaseResponseDto.success(blockingServiceFacade.bankrupt(suspensionCourtBankruptDto), xCallId);
  }

  @Override
  @Metric(processor = ControllerMetricProcessor.class, name = CHANGE,
      initErrorCodes = {415, 800, 904, 905, 906, 909, 914, 916, 1600, 1629, 1630}
  )
  @SingleMessageAudit("PPSA_BLOCK_CHANGE")
  public BaseResponseDto<BlockingResponseDto> change(ChangeReqDto changeReqDto, String mdmId, String xCallId) {
    String prodInstId = changeReqDto.getData().getId();
    putAuditParams(mdmId, prodInstId);
    return BaseResponseDto.success(blockingServiceFacade.change(changeReqDto), xCallId);
  }

  @Override
  @Metric(processor = ControllerMetricProcessor.class, name = CANCEL,
      initErrorCodes = {800, 904, 905, 909, 914, 916, 1600, 1629, 1630}
  )
  @SingleMessageAudit("PPSA_BLOCK_CANCEL")
  public BaseResponseDto<BlockingResponseDto> cancel(CancelRequestDto changeRequestDto, String mdmId, String xCallId) {
    String prodInstId = changeRequestDto.getData().getId();
    putAuditParams(mdmId, prodInstId);
    return BaseResponseDto.success(blockingServiceFacade.cancel(changeRequestDto), xCallId);
  }

  @Override
  @Metric(processor = ControllerMetricProcessor.class, name = CREATE_DB,
      initErrorCodes = {800, 905, 918, 919, 1600, 1629}
  )
  @SingleMessageAudit("PPSA_BLOCK_CREATE_DB")
  public BaseResponseDto<CreateDbResponseDto> createDb(CreateDbRequestDto requestDto, String mdmId, String xCallId) {
    String prodInstId = requestDto.getData().getId();
    putAuditParams(mdmId, prodInstId);
    return BaseResponseDto.success(blockingServiceFacade.createDb(requestDto), xCallId);
  }

  private void putAuditParams(String mdmId, String prodInstId) {
    additionalParamResolver.resolveAdditionalParam().put(MDM_ID, mdmId);
    additionalParamResolver.resolveAdditionalParam().put(PROD_INST_ID, prodInstId);
  }
}
