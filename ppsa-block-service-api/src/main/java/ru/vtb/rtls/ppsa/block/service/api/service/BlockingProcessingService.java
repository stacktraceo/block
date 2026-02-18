
package ru.vtb.rtls.ppsa.block.service.api.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.vtb.ppsa.block.model.dto.blocking.request.arrest.ArrestRequestDataDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.arrest.ArrestRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.cancel.CancelRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.change.ChangeReqDataDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.change.ChangeReqDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.common.CommonBlockingRequestDataDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.db.CreateDbRequestDataDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.db.CreateDbRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.suspension.SuspensionCourtBankruptDataDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.suspension.SuspensionCourtBankruptDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.techarrest.TechArrestRequestDataDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.techarrest.TechArrestRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.BlockingResponseDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.db.CreateDbResponseDto;
import ru.vtb.rtls.ppsa.api.generator.exception.PpsaBusinessException;
import ru.vtb.rtls.ppsa.block.service.api.dto.BlockingResultsDto;
import ru.vtb.rtls.ppsa.block.service.api.exception.FasException;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceRepository;
import ru.vtb.rtls.ppsa.dbmodel.EtagService;
import ru.vtb.rtls.ppsa.dbmodel.enums.InstanceStatus;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;

import java.util.List;
import java.util.UUID;

import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E1600;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E1603;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E1629;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E914;
import static ru.vtb.rtls.ppsa.generated.jooq.Tables.PRODUCT_INSTANCE;
import static ru.vtb.rtls.ppsa.generated.jooq.Tables.REGISTERS;

@Slf4j
@Service
@RequiredArgsConstructor
public class BlockingProcessingService {

  private final JooqProductInstanceRepository jooqProductInstanceRepository;
  private final BlockingService blockingService;
  private final CreateProductDbService createProductDbService;
  private final EtagService etagService;

  @Transactional(noRollbackFor = FasException.class)
  @Retryable(retryFor = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public BlockingResultsDto<BlockingResponseDto> createArrest(ArrestRequestDto arrestRequestDto) {
    ArrestRequestDataDto data = arrestRequestDto.getData();
    UUID productInstanceId = UUID.fromString(data.getId());
    String ownerId = data.getProductOwner().getId();
    ProductInstanceEntity productInstance = jooqProductInstanceRepository.findByIdWithLock(productInstanceId)
        .orElseThrow(() -> new PpsaBusinessException(E1600));
    if (productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      throw new PpsaBusinessException(E1629);
    }
    BlockingResultsDto<BlockingResponseDto> createArrestResp = blockingService.createArrest(arrestRequestDto, productInstance);
    postProcessing(productInstance, data.getProductInstanceBlock().getId(), ownerId);
    etagService.updateWithEtag(productInstance.getId(), List.of(PRODUCT_INSTANCE, REGISTERS));
    return createArrestResp;
  }

  @Transactional(noRollbackFor = FasException.class)
  @Retryable(retryFor = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public BlockingResultsDto<BlockingResponseDto> createTechArrest(TechArrestRequestDto techArrestRequestDto) {
    TechArrestRequestDataDto data = techArrestRequestDto.getData();
    UUID productInstanceId = UUID.fromString(data.getId());
    String ownerId = data.getProductOwner().getId();
    ProductInstanceEntity productInstance = jooqProductInstanceRepository.findByIdWithLock(productInstanceId)
        .orElseThrow(() -> new PpsaBusinessException(E1600));
    if (productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      throw new PpsaBusinessException(E1629);
    }
    BlockingResultsDto<BlockingResponseDto> createArrestResp = blockingService.createTechArrest(techArrestRequestDto, productInstance);
    postProcessing(productInstance, data.getProductInstanceBlock().getId(), ownerId);
    etagService.updateWithEtag(productInstance.getId(), List.of(PRODUCT_INSTANCE, REGISTERS));
    return createArrestResp;
  }

  @Transactional(noRollbackFor = FasException.class)
  @Retryable(retryFor = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public BlockingResultsDto<CreateDbResponseDto> createDb(CreateDbRequestDto createDbRequestDto) {
    CreateDbRequestDataDto data = createDbRequestDto.getData();
    UUID productInstanceId = UUID.fromString(data.getId());
    String ownerId = data.getProductOwner().getId();
    ProductInstanceEntity productInstance = jooqProductInstanceRepository.findByIdWithLock(productInstanceId)
        .orElseThrow(() -> new PpsaBusinessException(E1600));
    if (!productInstance.getMdmIdOwner().equals(ownerId)) {
      throw new PpsaBusinessException(E1603);
    }
    if (productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      throw new PpsaBusinessException(E1629);
    }
    BlockingResultsDto<CreateDbResponseDto> createDbResultsDto = createProductDbService.createDb(data, productInstance);
    postProcessing(productInstance, data.getProductInstanceBlock().getId(), ownerId);
    etagService.updateWithEtag(productInstance.getId(), List.of(PRODUCT_INSTANCE, REGISTERS));
    return createDbResultsDto;
  }

  private void postProcessing(ProductInstanceEntity productInstance, String blockId, String ownerId) {
    UUID productId = productInstance.getId();
    try {
      blockingService.performBlockPostProcessing(productId, blockId);
    } catch (RuntimeException exception) {
      log.info("Ошибка в библиотеке calc-balance-starter:", exception);
      throw new FasException(E914);
    }
  }

  @Transactional(noRollbackFor = FasException.class)
  @Retryable(retryFor = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public BlockingResultsDto<BlockingResponseDto> cancel(CancelRequestDto cancelRequestDto) {
    CommonBlockingRequestDataDto data = cancelRequestDto.getData();
    UUID productInstanceId = UUID.fromString(data.getId());
    String ownerId = data.getProductOwner().getId();
    ProductInstanceEntity productInstance = jooqProductInstanceRepository.findByIdWithLock(productInstanceId)
        .orElseThrow(() -> new PpsaBusinessException(E1600));
    if (productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      throw new PpsaBusinessException(E1629);
    }
    BlockingResultsDto<BlockingResponseDto> cancelResp =
        blockingService.cancelRequest(cancelRequestDto, productInstance);
    return processAndUpdateBlockingResponse(data, ownerId, productInstance, cancelResp);
  }

  @Transactional(noRollbackFor = FasException.class)
  @Retryable(retryFor = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public BlockingResultsDto<BlockingResponseDto> change(ChangeReqDto changeReqDto) {
    ChangeReqDataDto data = changeReqDto.getData();
    UUID productInstanceId = UUID.fromString(data.getId());
    String ownerId = data.getProductOwner().getId();
    ProductInstanceEntity productInstance = jooqProductInstanceRepository.findByIdWithLock(productInstanceId)
        .orElseThrow(() -> new PpsaBusinessException(E1600));
    if (productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      throw new PpsaBusinessException(E1629);
    }
    BlockingResultsDto<BlockingResponseDto> blockingResultsDto = blockingService.change(changeReqDto, productInstance);
    postProcessing(productInstance, data.getProductInstanceBlock().getId(), ownerId);
    etagService.updateWithEtag(productInstance.getId(), List.of(PRODUCT_INSTANCE, REGISTERS));
    return blockingResultsDto;
  }

  @Transactional(noRollbackFor = FasException.class)
  @Retryable(retryFor = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public BlockingResultsDto<BlockingResponseDto> court(SuspensionCourtBankruptDto suspensionCourtBankruptDto) {
    SuspensionContext ctx = loadAndValidateProductInstanceForSuspension(suspensionCourtBankruptDto);
    BlockingResultsDto<BlockingResponseDto> courtResp =
        blockingService.courtRequest(suspensionCourtBankruptDto, ctx.productInstance);
    return processAndUpdateBlockingResponse(ctx.data, ctx.ownerId, ctx.productInstance, courtResp);
  }

  @Transactional(noRollbackFor = FasException.class)
  @Retryable(retryFor = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public BlockingResultsDto<BlockingResponseDto> suspension(SuspensionCourtBankruptDto suspensionCourtBankruptDto) {
    SuspensionContext ctx = loadAndValidateProductInstanceForSuspension(suspensionCourtBankruptDto);
    BlockingResultsDto<BlockingResponseDto> suspensionResp =
        blockingService.suspensionRequest(suspensionCourtBankruptDto, ctx.productInstance);
    return processAndUpdateBlockingResponse(ctx.data, ctx.ownerId, ctx.productInstance, suspensionResp);
  }

  @Transactional(noRollbackFor = FasException.class)
  @Retryable(retryFor = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public BlockingResultsDto<BlockingResponseDto> bankrupt(SuspensionCourtBankruptDto suspensionCourtBankruptDto) {
    SuspensionContext ctx = loadAndValidateProductInstanceForSuspension(suspensionCourtBankruptDto);
    BlockingResultsDto<BlockingResponseDto> bankruptResp =
        blockingService.bankruptRequest(suspensionCourtBankruptDto, ctx.productInstance);
    return processAndUpdateBlockingResponse(ctx.data, ctx.ownerId, ctx.productInstance, bankruptResp);
  }

  private BlockingResultsDto<BlockingResponseDto> processAndUpdateBlockingResponse(
      CommonBlockingRequestDataDto data,
      String ownerId,
      ProductInstanceEntity productInstance,
      BlockingResultsDto<BlockingResponseDto> cancelResp
  ) {
    if (!productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      postProcessing(productInstance, data.getProductInstanceBlock().getId(), ownerId);
    }
    etagService.updateWithEtag(productInstance.getId(), List.of(PRODUCT_INSTANCE, REGISTERS));
    return cancelResp;
  }

  private SuspensionContext loadAndValidateProductInstanceForSuspension(SuspensionCourtBankruptDto suspensionCourtBankruptDto) {
    SuspensionCourtBankruptDataDto data = suspensionCourtBankruptDto.getData();
    UUID productInstanceId = UUID.fromString(data.getId());
    String ownerId = data.getProductOwner().getId();
    ProductInstanceEntity productInstance = jooqProductInstanceRepository.findByIdWithLock(productInstanceId)
        .orElseThrow(() -> new PpsaBusinessException(E1600));
    if (productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      throw new PpsaBusinessException(E1629);
    }
    return new SuspensionContext(data, ownerId, productInstance);
  }

  private record SuspensionContext(SuspensionCourtBankruptDataDto data, String ownerId,
                                   ProductInstanceEntity productInstance) {
  }
}
