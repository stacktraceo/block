package ru.vtb.rtls.ppsa.block.service.api.service;

import lombok.RequiredArgsConstructor;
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

@RequiredArgsConstructor
@Service
public class BlockingServiceFacade {

  private final BlockingProcessingService blockingProcessingService;

  public BlockingResponseDto createArrest(ArrestRequestDto createArrestReq) {
    BlockingResultsDto<BlockingResponseDto> result = blockingProcessingService.createArrest(createArrestReq);
    // TODO: Стриминг ProductInstanceEntity productInstance = result.getProductInstance();
    return result.getResponseData();
  }

  public CreateDbResponseDto createDb(CreateDbRequestDto createDbArrestReq) {
    BlockingResultsDto<CreateDbResponseDto> result = blockingProcessingService.createDb(createDbArrestReq);
    // TODO: Стриминг ProductInstanceEntity productInstance = result.getProductInstance();
    return result.getResponseData();
  }

  public BlockingResponseDto createTechArrest(TechArrestRequestDto createTechArrestReq) {
    BlockingResultsDto<BlockingResponseDto> result = blockingProcessingService.createTechArrest(createTechArrestReq);
    // TODO: Стриминг ProductInstanceEntity productInstance = result.getProductInstance();
    return result.getResponseData();
  }

  public BlockingResponseDto cancel(CancelRequestDto cancelReq) {
    BlockingResultsDto<BlockingResponseDto> result = blockingProcessingService.cancel(cancelReq);
    // TODO: Стриминг ProductInstanceEntity productInstance = result.getProductInstance();
    return result.getResponseData();
  }

  public BlockingResponseDto change(ChangeReqDto changeReq) {
    BlockingResultsDto<BlockingResponseDto> result = blockingProcessingService.change(changeReq);
    // TODO: Стриминг ProductInstanceEntity productInstance = result.getProductInstance();
    return result.getResponseData();
  }

  public BlockingResponseDto court(SuspensionCourtBankruptDto courtReq) {
    BlockingResultsDto<BlockingResponseDto> result = blockingProcessingService.court(courtReq);
    // TODO: Стриминг ProductInstanceEntity productInstance = result.getProductInstance();
    return result.getResponseData();
  }

  public BlockingResponseDto suspension(SuspensionCourtBankruptDto suspensionReq) {
    BlockingResultsDto<BlockingResponseDto> result = blockingProcessingService.suspension(suspensionReq);
    // TODO: Стриминг ProductInstanceEntity productInstance = result.getProductInstance();
    return result.getResponseData();
  }

  public BlockingResponseDto bankrupt(SuspensionCourtBankruptDto bankruptReq) {
    BlockingResultsDto<BlockingResponseDto> result = blockingProcessingService.bankrupt(bankruptReq);
    // TODO: Стриминг ProductInstanceEntity productInstance = result.getProductInstance();
    return result.getResponseData();
  }
}
