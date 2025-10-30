
package ru.vtb.rtls.ppsa.block.service.api.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.vtb.ppsa.block.ProductInstanceBlockType;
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
import ru.vtb.rtls.ppsa.block.service.api.dto.BlockingResultsDto;
import ru.vtb.rtls.ppsa.block.service.api.exception.BusinessServiceException;
import ru.vtb.rtls.ppsa.block.service.api.exception.FasException;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceRepository;
import ru.vtb.rtls.ppsa.dbmodel.enums.InstanceStatus;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static ru.vtb.ppsa.block.ProductInstanceBlockType.BANKRUPT;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.COURT_ID;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.COURT_ID_ARBTR;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.SUSPENSION_DEATH;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.SUSPENSION_FNS_00;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.SUSPENSION_FNS_02;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E1600;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E1603;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E1629;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E800;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E914;

@Slf4j
@Service
@RequiredArgsConstructor
public class BlockingProcessingService {

  private static final List<ProductInstanceBlockType> SUSPENSION_VALID_BLOCK_TYPES = List.of(SUSPENSION_DEATH,
      SUSPENSION_FNS_00, SUSPENSION_FNS_02);
  private static final List<ProductInstanceBlockType> COURT_VALID_BLOCK_TYPES = List.of(COURT_ID, COURT_ID_ARBTR);
  private static final List<ProductInstanceBlockType> BANKRUPT_VALID_BLOCK_TYPES = List.of(BANKRUPT);

  private final JooqProductInstanceRepository jooqProductInstanceRepository;
  private final BlockingService blockingService;
  private final CreateProductDbService createProductDbService;

  @Transactional(noRollbackFor = FasException.class)
  @Retryable(include = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public BlockingResultsDto<BlockingResponseDto> createArrest(ArrestRequestDto arrestRequestDto) {
    ArrestRequestDataDto data = arrestRequestDto.getData();
    UUID productInstanceId = UUID.fromString(data.getId());
    String ownerId = data.getProductOwner().getId();
    ProductInstanceEntity productInstance = jooqProductInstanceRepository.findByIdWithLock(productInstanceId)
            .orElseThrow(() -> new BusinessServiceException(E1600));
    if (productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      throw new BusinessServiceException(E1629);
    }
    BlockingResultsDto<BlockingResponseDto> createArrestResp = blockingService.createArrest(arrestRequestDto, productInstance);
    postProcessing(productInstance, data.getProductInstanceBlock().getId(), ownerId);
    return createArrestResp;
  }

  @Transactional(noRollbackFor = FasException.class)
  @Retryable(include = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public BlockingResultsDto<BlockingResponseDto> createTechArrest(TechArrestRequestDto techArrestRequestDto) {
    TechArrestRequestDataDto data = techArrestRequestDto.getData();
    UUID productInstanceId = UUID.fromString(data.getId());
    String ownerId = data.getProductOwner().getId();
    ProductInstanceEntity productInstance = jooqProductInstanceRepository.findByIdWithLock(productInstanceId)
        .orElseThrow(() -> new BusinessServiceException(E1600));
    if (productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      throw new BusinessServiceException(E1629);
    }
    BlockingResultsDto<BlockingResponseDto> createArrestResp = blockingService.createTechArrest(techArrestRequestDto, productInstance);
    postProcessing(productInstance, data.getProductInstanceBlock().getId(), ownerId);
    return createArrestResp;
  }

  @Transactional(noRollbackFor = FasException.class)
  @Retryable(include = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public BlockingResultsDto<CreateDbResponseDto> createDb(CreateDbRequestDto createDbRequestDto) {
    CreateDbRequestDataDto data = createDbRequestDto.getData();
    UUID productInstanceId = UUID.fromString(data.getId());
    String ownerId = data.getProductOwner().getId();
    ProductInstanceEntity productInstance = jooqProductInstanceRepository.findByIdWithLock(productInstanceId)
        .orElseThrow(() -> new BusinessServiceException(E1600));
    if (!productInstance.getMdmIdOwner().equals(ownerId)) {
      throw new BusinessServiceException(E1603);
    }
    if (productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      throw new BusinessServiceException(E1629);
    }
    BlockingResultsDto<CreateDbResponseDto> createDbResultsDto = createProductDbService.createDb(data, productInstance);
    postProcessing(productInstance, data.getProductInstanceBlock().getId(), ownerId);
    return createDbResultsDto;
  }

  private void postProcessing(ProductInstanceEntity productInstance, String blockId, String ownerId) {
    UUID productId = productInstance.getId();
    try {
      blockingService.performBlockPostProcessing(productId, blockId);
    } catch (RuntimeException exception) {
      log.error("Ошибка в библиотеке calc-balance-starter:", exception);
      throw new FasException(E914);
    } finally {
      //TODO отправка события расчета
    }
  }

  @Transactional(noRollbackFor = FasException.class)
  @Retryable(include = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public BlockingResultsDto<BlockingResponseDto> cancel(CancelRequestDto cancelRequestDto) {
    CommonBlockingRequestDataDto data = cancelRequestDto.getData();
    UUID productInstanceId = UUID.fromString(data.getId());
    String ownerId = data.getProductOwner().getId();
    ProductInstanceEntity productInstance = jooqProductInstanceRepository.findByIdWithLock(productInstanceId)
        .orElseThrow(() -> new BusinessServiceException(E1600));
    if (productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      throw new BusinessServiceException(E1629);
    }
    BlockingResultsDto<BlockingResponseDto> cancelResp = blockingService.cancelRequest(cancelRequestDto, productInstance);
    if (!productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      postProcessing(productInstance, data.getProductInstanceBlock().getId(), ownerId);
    }
    return cancelResp;
  }

  @Transactional(noRollbackFor = FasException.class)
  @Retryable(include = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public BlockingResultsDto<BlockingResponseDto> change(ChangeReqDto changeReqDto) {
    ChangeReqDataDto data = changeReqDto.getData();
    UUID productInstanceId = UUID.fromString(data.getId());
    String ownerId = data.getProductOwner().getId();
    if (changeReqDto.getData().getProductInstanceBlock().getAmount().getValue().compareTo(BigDecimal.valueOf(0)) <= 0) {
      throw new BusinessServiceException(E800, ", поле Amount меньше 0");
    }
    ProductInstanceEntity productInstance = jooqProductInstanceRepository.findByIdWithLock(productInstanceId)
        .orElseThrow(() -> new BusinessServiceException(E1600));
    if (productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      throw new BusinessServiceException(E1629);
    }
    BlockingResultsDto<BlockingResponseDto> blockingResultsDto = blockingService.change(changeReqDto, productInstance);
    postProcessing(productInstance, data.getProductInstanceBlock().getId(), ownerId);
    return blockingResultsDto;
  }

  @Transactional(noRollbackFor = FasException.class)
  @Retryable(include = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public BlockingResultsDto<BlockingResponseDto> court(SuspensionCourtBankruptDto suspensionCourtBankruptDto) {
    SuspensionCourtBankruptDataDto data = suspensionCourtBankruptDto.getData();
    UUID productInstanceId = UUID.fromString(data.getId());
    String ownerId = data.getProductOwner().getId();
    ProductInstanceEntity productInstance = jooqProductInstanceRepository.findByIdWithLock(productInstanceId)
        .orElseThrow(() -> new BusinessServiceException(E1600));
    if (productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      throw new BusinessServiceException(E1629);
    }
    BlockingResultsDto<BlockingResponseDto> courtResp =
        blockingService.courtRequest(suspensionCourtBankruptDto, productInstance, COURT_VALID_BLOCK_TYPES);
    if (!productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      postProcessing(productInstance, data.getProductInstanceBlock().getId(), ownerId);
    }
    return courtResp;
  }

  @Transactional(noRollbackFor = FasException.class)
  @Retryable(include = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public BlockingResultsDto<BlockingResponseDto> suspension(SuspensionCourtBankruptDto suspensionCourtBankruptDto) {
    SuspensionCourtBankruptDataDto data = suspensionCourtBankruptDto.getData();
    UUID productInstanceId = UUID.fromString(data.getId());
    String ownerId = data.getProductOwner().getId();
    ProductInstanceEntity productInstance = jooqProductInstanceRepository.findByIdWithLock(productInstanceId)
        .orElseThrow(() -> new BusinessServiceException(E1600));
    if (productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      throw new BusinessServiceException(E1629);
    }
    BlockingResultsDto<BlockingResponseDto> suspensionResp =
        blockingService.suspensionRequest(suspensionCourtBankruptDto, productInstance, SUSPENSION_VALID_BLOCK_TYPES);
    if (!productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      postProcessing(productInstance, data.getProductInstanceBlock().getId(), ownerId);
    }
    return suspensionResp;
  }

  @Transactional(noRollbackFor = FasException.class)
  @Retryable(include = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public BlockingResultsDto<BlockingResponseDto> bankrupt(SuspensionCourtBankruptDto suspensionCourtBankruptDto) {
    SuspensionCourtBankruptDataDto data = suspensionCourtBankruptDto.getData();
    UUID productInstanceId = UUID.fromString(data.getId());
    String ownerId = data.getProductOwner().getId();
    ProductInstanceEntity productInstance = jooqProductInstanceRepository.findByIdWithLock(productInstanceId)
        .orElseThrow(() -> new BusinessServiceException(E1600));
    if (productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      throw new BusinessServiceException(E1629);
    }
    BlockingResultsDto<BlockingResponseDto> bankruptResp =
        blockingService.bankruptRequest(suspensionCourtBankruptDto, productInstance, BANKRUPT_VALID_BLOCK_TYPES);
    if (!productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      postProcessing(productInstance, data.getProductInstanceBlock().getId(), ownerId);
    }
    return bankruptResp;
  }
}
