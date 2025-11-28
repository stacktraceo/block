package ru.vtb.rtls.ppsa.block.service.api.service;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import ru.vtb.ppsa.block.model.dto.blocking.response.BlockingResponseDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.ProductInstanceBlockResponseDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.db.CreateDbResponseDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.BlockingResultsDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto.EventStreamingDto;
import ru.vtb.rtls.ppsa.block.service.api.kafka.sender.KafkaEventSender;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;
import ru.vtb.rtls.ppsa.ppsalogicmodel.Event;

@ExtendWith(MockitoExtension.class)
class StreamingServiceTest {

  @Mock
  private EventBuilderService eventBuilderService;

  @Mock
  private KafkaEventSender kafkaEventSender;

  private StreamingService streamingService;

  @BeforeEach
  void setUp() {
    streamingService = new StreamingService(eventBuilderService, kafkaEventSender);
  }

  @Test
  @DisplayName("streamBlocking: строит Event и отправляет в Kafka")
  void streamBlocking_buildsEventAndSends() {
    // given
    UUID productInstanceId = UUID.randomUUID();

    ProductInstanceEntity productInstance = new ProductInstanceEntity();
    productInstance.setId(productInstanceId);

    ProductInstanceBlockResponseDto blockDto = new ProductInstanceBlockResponseDto();
    blockDto.setId("BLOCK-1");

    BlockingResponseDto response = new BlockingResponseDto();
    response.setProductInstanceBlock(blockDto);

    BlockingResultsDto<BlockingResponseDto> result =
        new BlockingResultsDto<>(productInstance, response);

    Event event = Mockito.mock(Event.class);
    when(eventBuilderService.buildBlockEvent(eq(productInstanceId), eq("BLOCK-1")))
        .thenReturn(event);

    // when
    streamingService.streamBlocking(result);

    // then
    verify(eventBuilderService).buildBlockEvent(eq(productInstanceId), eq("BLOCK-1"));
    verify(kafkaEventSender).sendEvent(eq(event));
    verifyNoMoreInteractions(eventBuilderService, kafkaEventSender);
  }

  @Test
  @DisplayName("streamDb: строит Event и отправляет в Kafka")
  void streamDb_buildsEventAndSends() {
    // given
    UUID productInstanceId = UUID.randomUUID();

    ProductInstanceEntity productInstance = new ProductInstanceEntity();
    productInstance.setId(productInstanceId);

    ProductInstanceBlockResponseDto blockDto = new ProductInstanceBlockResponseDto();
    blockDto.setId("DB-BLOCK-1");

    CreateDbResponseDto response = new CreateDbResponseDto();
    response.setProductInstanceBlock(blockDto);

    BlockingResultsDto<CreateDbResponseDto> result =
        new BlockingResultsDto<>(productInstance, response);

    Event event = Mockito.mock(Event.class);
    when(eventBuilderService.buildBlockEvent(eq(productInstanceId), eq("DB-BLOCK-1")))
        .thenReturn(event);

    // when
    streamingService.streamDb(result);

    // then
    verify(eventBuilderService).buildBlockEvent(eq(productInstanceId), eq("DB-BLOCK-1"));
    verify(kafkaEventSender).sendEvent(eq(event));
    verifyNoMoreInteractions(eventBuilderService, kafkaEventSender);
  }

  @Test
  @DisplayName("streamDkkfm: строит Event и отправляет в Kafka")
  void streamDkkfm_buildsEventAndSends() {
    // given
    UUID productInstanceId = UUID.randomUUID();

    ProductInstanceEntity productInstance = new ProductInstanceEntity();
    productInstance.setId(productInstanceId);

    EventStreamingDto dto = new EventStreamingDto(productInstance, "DKKFM-1");

    Event event = Mockito.mock(Event.class);
    when(eventBuilderService.buildBlockEvent(eq(productInstanceId), eq("DKKFM-1")))
        .thenReturn(event);

    // when
    streamingService.streamDkkfm(dto);

    // then
    verify(eventBuilderService).buildBlockEvent(eq(productInstanceId), eq("DKKFM-1"));
    verify(kafkaEventSender).sendEvent(eq(event));
    verifyNoMoreInteractions(eventBuilderService, kafkaEventSender);
  }
}

