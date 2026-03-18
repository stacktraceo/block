package ru.vtb.rtls.ppsa.block.service.api.service.dkkfm;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.DkkfmRequestDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.DkkfmResponseAckRequestDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.DkkfmResponseDataDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.ResponseAckRequestDetailsDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.enums.ResponseResultType;
import ru.vtb.rtls.ppsa.block.service.api.service.StreamingService;

@Slf4j
@Service
@RequiredArgsConstructor
public class DkkfmBlockingServiceFacade {
  private final DkkfmBlockingService blockingService;
  private final StreamingService streamingService;

  public void processRequest(DkkfmRequestDto requestDto) {
    String requestId = requestDto.getRequest().getRequestId();
    String clientId = requestDto.getProducts().get(0).getClientId() != null ? requestDto
              .getProducts().get(0).getClientId() : "";
    log.info("# Начало создания DKKFM, requestId={}, mdmId={}", requestId, clientId);
    DkkfmResponseDataDto responseDto = blockingService.handleBlockChange(requestDto);
    responseDto.getEventStreamingDtoList()
        .forEach(streamingService::streamDkkfm);
    log.info("# Создание DKKFM окончено, requestId={}, mdmId={}", requestId, clientId);
  }

  public void processResponseAck(DkkfmResponseAckRequestDto requestDto) {
    ResponseAckRequestDetailsDto responseDetails = requestDto.getTechResponse();
    if (responseDetails.getTechResponse() == ResponseResultType.ERROR) {
      log.info("Получена ошибка обработки ответа с id {} в ДККФМ: {}",
          responseDetails.getResponseId(),
          responseDetails.getErrorDescription());
    } else {
      log.info("Получено подтверждение успешной обработки ответа id {} в ДККФМ",
          responseDetails.getResponseId());
    }
  }
}
