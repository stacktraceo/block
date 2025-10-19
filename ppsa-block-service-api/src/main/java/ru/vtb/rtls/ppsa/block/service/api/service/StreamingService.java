package ru.vtb.rtls.ppsa.block.service.api.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.vtb.ppsa.block.model.dto.blocking.response.BlockingResponseDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.db.CreateDbResponseDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.BlockingResultsDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.EventStreamingDto;
import ru.vtb.rtls.ppsa.block.service.api.kafka.sender.KafkaEventSender;
import ru.vtb.rtls.ppsa.ppsalogicmodel.Event;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class StreamingService {

  private final EventBuilderService eventBuilderService;
  private final KafkaEventSender kafkaEventSender;

  public void streamBlocking(BlockingResultsDto<? extends BlockingResponseDto> result) {
    UUID productInstanceId = result.getProductInstance().getId();
    String blockGuid = result.getResponseData().getProductInstanceBlock().getId();
    doStream(productInstanceId, blockGuid);
  }

  public void streamDb(BlockingResultsDto<CreateDbResponseDto> result) {
    UUID productInstanceId = result.getProductInstance().getId();
    String blockGuid = result.getResponseData().getProductInstanceBlock().getId();
    doStream(productInstanceId, blockGuid);
  }

  public void streamDkkfm(EventStreamingDto dto) {
    UUID productInstanceId = dto.productInstance().getId();
    String blockGuid = dto.blockGuid();
    doStream(productInstanceId, blockGuid);
  }

  private void doStream(UUID productInstanceId, String blockGuid) {
    Event event = eventBuilderService.buildEvent(productInstanceId, blockGuid);
    kafkaEventSender.sendEvent(event);
  }

}
