package ru.vtb.rtls.ppsa.block.service.api.facade;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.vtb.ppsa.block.model.dto.blocking.request.arrest.ArrestRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.cancel.CancelRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.change.ChangeReqDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.db.CreateDbRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.suspension.SuspensionCourtBankruptDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.techarrest.TechArrestRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.BlockingResponseDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.db.CreateDbResponseDto;
import ru.vtb.rtls.ppsa.block.service.api.dto.BlockingResultsDto;
import ru.vtb.rtls.ppsa.block.service.api.service.BlockingProcessingService;
import ru.vtb.rtls.ppsa.block.service.api.service.StreamingService;

@Slf4j
@RequiredArgsConstructor
@Service
public class BlockingServiceFacade {
  private final BlockingProcessingService blockingProcessingService;
  private final StreamingService streamingService;

  public BlockingResponseDto createArrest(ArrestRequestDto createArrestReq) {
    log.info("# Начало создания Arrest");
    BlockingResultsDto<BlockingResponseDto> result = blockingProcessingService.createArrest(createArrestReq);
    streamingService.streamBlocking(result);
    log.info("# Создание Arrest окончено");
    return result.getResponseData();
  }

  public CreateDbResponseDto createDb(CreateDbRequestDto createDbArrestReq) {
    log.info("# Начало создания DB");
    BlockingResultsDto<CreateDbResponseDto> result = blockingProcessingService.createDb(createDbArrestReq);
    streamingService.streamDb(result);
    log.info("# Создание DB окончено");
    return result.getResponseData();
  }

  public BlockingResponseDto createTechArrest(TechArrestRequestDto createTechArrestReq) {
    log.info("# Начало создания TechArrest");
    BlockingResultsDto<BlockingResponseDto> result = blockingProcessingService.createTechArrest(createTechArrestReq);
    streamingService.streamBlocking(result);
    log.info("# Создание TechArrest окончено");
    return result.getResponseData();
  }

  public BlockingResponseDto cancel(CancelRequestDto cancelReq) {
    log.info("# Начало отмены блокировки/ареста");
    BlockingResultsDto<BlockingResponseDto> result = blockingProcessingService.cancel(cancelReq);
    streamingService.streamBlocking(result);
    log.info("# Отмена блокировки/ареста окончено");
    return result.getResponseData();
  }

  public BlockingResponseDto change(ChangeReqDto changeReq) {
    log.info("# Начало изменения блокировки/ареста");
    BlockingResultsDto<BlockingResponseDto> result = blockingProcessingService.change(changeReq);
    streamingService.streamBlocking(result);
    log.info("# Изменение блокировки/ареста окончено");
    return result.getResponseData();
  }

  public BlockingResponseDto court(SuspensionCourtBankruptDto courtReq) {
    log.info("# Начало создания Court");
    BlockingResultsDto<BlockingResponseDto> result = blockingProcessingService.court(courtReq);
    streamingService.streamBlocking(result);
    log.info("# Создание Court окончено");
    return result.getResponseData();
  }

  public BlockingResponseDto suspension(SuspensionCourtBankruptDto suspensionReq) {
    log.info("# Начало создания Suspension");
    BlockingResultsDto<BlockingResponseDto> result = blockingProcessingService.suspension(suspensionReq);
    streamingService.streamBlocking(result);
    log.info("# Создание Suspension окончено");
    return result.getResponseData();
  }

  public BlockingResponseDto bankrupt(SuspensionCourtBankruptDto bankruptReq) {
    log.info("# Начало создания Bankrupt");
    BlockingResultsDto<BlockingResponseDto> result = blockingProcessingService.bankrupt(bankruptReq);
    streamingService.streamBlocking(result);
    log.info("# Создание Bankrupt окончено");
    return result.getResponseData();
  }
}
