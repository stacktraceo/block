package ru.vtb.rtls.ppsa.block.service.api.streaming;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.vtb.ppsa.block.model.dto.base.BusinessEvent;
import ru.vtb.ppsa.block.model.dto.base.StreamEventTypeEnum;
import ru.vtb.rtls.ppsa.block.service.api.dto.OperationResultsDto;

@Slf4j
@Service
@RequiredArgsConstructor
public class PrpStreamService {

  public void prpStreaming(StreamEventTypeEnum typeEnum, OperationResultsDto operationDto, BusinessEvent businessEvent) {
    // TODO добавить логику
    log.warn("TODO");
  }

}
