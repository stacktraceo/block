package ru.vtb.rtls.ppsa.block.service.api.service.dkkfm;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;
import ru.vtb.rtls.ppsa.block.service.api.dto.ProductInstancePrpDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.DkkfmRequestDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.DkkfmResponseAckRequestDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.DkkfmResponseDataDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.PrpStreamingDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.ResponseAckRequestDetailsDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.enums.ResponseResultType;
import ru.vtb.rtls.ppsa.block.service.api.streaming.PrpStreamService;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;

import java.time.LocalDate;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class DkkfmBlockingServiceFacade {
  private final DkkfmBlockingService blockingService;
  private final PrpStreamService prpStreamService;
  private final TimeService timeService;

  public void processRequest(DkkfmRequestDto requestDto) {
    String requestId = requestDto.getRequest().getRequestId();
    log.info("# Начало создания DKKFM, requestId={}", requestId);
    DkkfmResponseDataDto responseDto = blockingService.handleBlockChange(requestDto);
    responseDto.getPrpStreamingDtoList().forEach(this::prpStream);
    log.info("# Создание DKKFM окончено, requestId={}", requestId);
  }

  public void processResponseAck(DkkfmResponseAckRequestDto requestDto) {
    ResponseAckRequestDetailsDto responseDetails = requestDto.getTechResponse();
    if (responseDetails.getTechResponse() == ResponseResultType.ERROR) {
      log.error("Получена ошибка обработки ответа с id {} в ДККФМ: {}",
          responseDetails.getResponseId(),
          responseDetails.getErrorDescription());
    } else {
      log.info("Получено подтверждение успешной обработки ответа id {} в ДККФМ",
          responseDetails.getResponseId());
    }
  }

  protected void prpStream(PrpStreamingDto prpStreamingDto) {
    if (prpStreamingDto != null) {
      ProductInstanceEntity productInstance = prpStreamingDto.productInstance();
//      TODO etagList
      try {
        mapToProductInstancePrpDto(productInstance);
      } catch (RuntimeException e) {
        String mdmId = productInstance.getMdmIdOwner();
        UUID prodInstId = productInstance.getId();
        log.error("Экземпляр продукта с id = {}, mdmId = {} - Ошибка {}", prodInstId, mdmId, e.getMessage(), e);
      }
    }
  }

  private ProductInstancePrpDto mapToProductInstancePrpDto(ProductInstanceEntity entity) {
    if (entity != null) {
      return new ProductInstancePrpDto(
            entity.getId(),
              entity.getMdmIdOwner(),
              null,
              entity.getStatus(),
              null,
              null,
              null,
              LocalDate.now(),
              null,
              null,
              null,
              entity.getProductInstanceNumber(),
              null,
              entity.getProductId()
      );
    }
    return null;
  }
}
