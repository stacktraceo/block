package ru.vtb.rtls.ppsa.block.service.api.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.RestController;
import ru.vtb.ppsa.block.model.dto.BaseResponseDto;
import ru.vtb.ppsa.block.model.dto.livingwage.BaseResponseDataDto;
import ru.vtb.ppsa.block.model.dto.livingwage.cancel.CancelRequestDto;
import ru.vtb.ppsa.block.model.dto.livingwage.create.CreateRequestDto;
import ru.vtb.ppsa.block.model.dto.livingwage.recalculation.ConditionRecalculationDto;
import ru.vtb.ppsa.block.resource.LivingWageResource;
import ru.vtb.rtls.ppsa.block.service.api.exception.RequestDuplicateException;
import ru.vtb.rtls.ppsa.block.service.api.facade.LivingWageFacade;
import ru.vtb.rtls.ppsa.block.service.api.utils.Constants.Systems;
import ru.vtb.rtls.ppsa.observability.audit.annotation.SingleMessageAudit;
import ru.vtb.rtls.ppsa.observability.audit.resolver.SingleMessageServletWebAdditionalParamResolver;
import ru.vtb.rtls.ppsa.observability.metrics.infrastructure.annotation.Metric;
import ru.vtb.rtls.ppsa.observability.metrics.infrastructure.processor.ControllerMetricProcessor;

import java.util.UUID;

import static ru.vtb.rtls.ppsa.block.service.api.metric.LwMetricNames.CANCEL_LW;
import static ru.vtb.rtls.ppsa.block.service.api.metric.LwMetricNames.CREATE_LW;
import static ru.vtb.rtls.ppsa.block.service.api.metric.LwMetricNames.RECALC_LW;
import static ru.vtb.rtls.ppsa.block.service.api.metric.LwMetricNames.RECALC_MONTH_LW;
import static ru.vtb.rtls.ppsa.block.service.api.utils.AuditAdditionalParamsConstants.MDM_ID;
import static ru.vtb.rtls.ppsa.block.service.api.utils.AuditAdditionalParamsConstants.PROD_INST_ID;

@Slf4j
@RestController
@RequiredArgsConstructor
public class LivingWageController implements LivingWageResource {

  private final SingleMessageServletWebAdditionalParamResolver additionalParamResolver;
  private final LivingWageFacade livingWageFacade;

  @Override
  @Metric(processor = ControllerMetricProcessor.class, name = CREATE_LW,
      initErrorCodes = {800, 1600, 1604, 1605, 1606, 1629, 2000})
  @SingleMessageAudit("PPSA_CREATE_LIVING_WAGE")
  public BaseResponseDto<BaseResponseDataDto> createLw(String mdmId, String callId, String messageId,
                                                       String initiatorService, String initiatorHost,
                                                       CreateRequestDto createRequestDto) {
    String dataId = createRequestDto.getData().getId();
    putAuditParams(mdmId, dataId);
    try {
      livingWageFacade.createLw(createRequestDto.getData(), UUID.fromString(messageId), mdmId);
    } catch (RequestDuplicateException rde) {
      return buildRequestDuplicateResponse(dataId, callId);
    }
    return BaseResponseDto.success(new BaseResponseDataDto(dataId, Systems.PPSA), callId);
  }

  @Override
  @Metric(processor = ControllerMetricProcessor.class, name = CANCEL_LW,
      initErrorCodes = {800, 1600, 1606, 1629, 2000})
  @SingleMessageAudit("PPSA_CANCEL_LIVING_WAGE")
  public BaseResponseDto<BaseResponseDataDto> cancelLw(String mdmId, String callId, String messageId,
                                                       String initiatorService, String initiatorHost,
                                                       CancelRequestDto cancelRequestDto) {
    String dataId = cancelRequestDto.getData().getId();
    putAuditParams(mdmId, dataId);
    try {
      livingWageFacade.cancelLw(cancelRequestDto.getData(), UUID.fromString(messageId), mdmId);
    } catch (RequestDuplicateException rde) {
      return buildRequestDuplicateResponse(dataId, callId);
    }
    return BaseResponseDto.success(new BaseResponseDataDto(dataId, Systems.PPSA), callId);
  }

  @Override
  @Metric(processor = ControllerMetricProcessor.class, name = RECALC_LW)
  public BaseResponseDto<BaseResponseDataDto> recalculations(String callId, String initiatorService,
                                                             ConditionRecalculationDto conditionRecalculationDto) {
    UUID conditionId = conditionRecalculationDto.conditionId();
    log.debug("REST recalculations, conditionId = [{}]", conditionId);
    livingWageFacade.recalculations(conditionRecalculationDto);
    return BaseResponseDto.success(new BaseResponseDataDto(conditionId.toString(), Systems.PPSA), callId);
  }

  @Override
  @Metric(processor = ControllerMetricProcessor.class, name = RECALC_MONTH_LW)
  public BaseResponseDto<BaseResponseDataDto> monthRecalculation(String callId, String initiatorService,
                                                                 ConditionRecalculationDto conditionRecalculationDto) {
    UUID conditionId = conditionRecalculationDto.conditionId();
    log.debug("REST month recalculation, conditionId = [{}]", conditionId);
    livingWageFacade.monthRecalculation(conditionRecalculationDto);
    return BaseResponseDto.success(new BaseResponseDataDto(conditionId.toString(), Systems.PPSA), callId);
  }

  private void putAuditParams(String mdmId, String prodInstId) {
    additionalParamResolver.resolveAdditionalParam().put(MDM_ID, mdmId);
    additionalParamResolver.resolveAdditionalParam().put(PROD_INST_ID, prodInstId);
  }

  private BaseResponseDto<BaseResponseDataDto> buildRequestDuplicateResponse(String dataId, String callId) {
    return BaseResponseDto.successWithCodeAndMessage(
        new BaseResponseDataDto(dataId, Systems.PPSA),
        callId,
        RequestDuplicateException.ERROR_CODE,
        RequestDuplicateException.ERROR_MESSAGE);
  }

}
