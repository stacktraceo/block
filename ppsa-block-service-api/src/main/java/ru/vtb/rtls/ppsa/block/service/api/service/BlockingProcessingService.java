
package ru.vtb.rtls.ppsa.block.service.api.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.vtb.ppsa.block.ProductInstanceBlockType;
import ru.vtb.ppsa.block.api.rest.model.BankruptReq;
import ru.vtb.ppsa.block.api.rest.model.CancelReq;
import ru.vtb.ppsa.block.api.rest.model.CancelReqData;
import ru.vtb.ppsa.block.api.rest.model.CancelResp;
import ru.vtb.ppsa.block.api.rest.model.ChangeReq;
import ru.vtb.ppsa.block.api.rest.model.ChangeReqData;
import ru.vtb.ppsa.block.api.rest.model.ChangeResp;
import ru.vtb.ppsa.block.api.rest.model.CourtReq;
import ru.vtb.ppsa.block.api.rest.model.CreateArrestReq;
import ru.vtb.ppsa.block.api.rest.model.CreateArrestReqData;
import ru.vtb.ppsa.block.api.rest.model.CreateArrestResp;
import ru.vtb.ppsa.block.api.rest.model.CreateDbArrestReq;
import ru.vtb.ppsa.block.api.rest.model.CreateDbArrestReqData;
import ru.vtb.ppsa.block.api.rest.model.CreateDbArrestResp;
import ru.vtb.ppsa.block.api.rest.model.CreateTechArrestReq;
import ru.vtb.ppsa.block.api.rest.model.CreateTechArrestReqData;
import ru.vtb.ppsa.block.api.rest.model.CreateTechArrestResp;
import ru.vtb.ppsa.block.api.rest.model.SuspensionCourtBankruptReqData;
import ru.vtb.ppsa.block.api.rest.model.SuspensionCourtBankruptResp;
import ru.vtb.ppsa.block.api.rest.model.SuspensionReq;
import ru.vtb.rtls.ppsa.block.service.api.dto.BlockingResultsDto;
import ru.vtb.rtls.ppsa.block.service.api.exception.BusinessServiceException;
import ru.vtb.rtls.ppsa.block.service.api.exception.FasException;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceRepository;
import ru.vtb.rtls.ppsa.dbmodel.enums.InstanceStatus;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;

import java.util.List;
import java.util.UUID;

import static ru.vtb.ppsa.block.ProductInstanceBlockType.BANKRUPT;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.COURT_ID;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.COURT_ID_ARBTR;
import static ru.vtb.ppsa.block.ProductInstanceBlockType.SUSPENSION_DEATH;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E1600;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E1629;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E914;

@Slf4j
@Service
@RequiredArgsConstructor
public class BlockingProcessingService {

  private static final List<ProductInstanceBlockType> SUSPENSION_VALID_BLOCK_TYPES = List.of(SUSPENSION_DEATH);
  private static final List<ProductInstanceBlockType> COURT_VALID_BLOCK_TYPES = List.of(COURT_ID, COURT_ID_ARBTR);
  private static final List<ProductInstanceBlockType> BANKRUPT_VALID_BLOCK_TYPES = List.of(BANKRUPT);

  private final JooqProductInstanceRepository jooqProductInstanceRepository;
  private final BlockingService blockingService;
  private final CreateProductDbService createProductDbService;

  @Transactional(noRollbackFor = RuntimeException.class)
  @Retryable(include = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public BlockingResultsDto<CreateArrestResp> createArrest(CreateArrestReq createArrestReq) {
    CreateArrestReqData data = createArrestReq.getData();
    UUID productInstanceId = UUID.fromString(data.getId());
    String ownerId = data.getProductOwner().getId();
    ProductInstanceEntity productInstance = jooqProductInstanceRepository.findById(productInstanceId)
            .orElseThrow(() -> new BusinessServiceException(E1600));
    if (productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      throw new BusinessServiceException(E1629);
    }
    BlockingResultsDto<CreateArrestResp> createArrestResp = blockingService.createArrest(createArrestReq, productInstance);
    postProcessing(productInstance, data.getProductInstanceBlock().getId(), ownerId);
    return createArrestResp;
  }

  @Transactional(noRollbackFor = RuntimeException.class)
  @Retryable(include = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public BlockingResultsDto<CreateTechArrestResp> createTechArrest(CreateTechArrestReq createTechArrestReq) {
    CreateTechArrestReqData data = createTechArrestReq.getData();
    UUID productInstanceId = UUID.fromString(data.getId());
    String ownerId = data.getProductOwner().getId();
    ProductInstanceEntity productInstance = jooqProductInstanceRepository.findById(productInstanceId)
        .orElseThrow(() -> new BusinessServiceException(E1600));
    if (productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      throw new BusinessServiceException(E1629);
    }
    BlockingResultsDto<CreateTechArrestResp> createArrestResp = blockingService.createTechArrest(createTechArrestReq, productInstance);
    postProcessing(productInstance, data.getProductInstanceBlock().getId(), ownerId);
    return createArrestResp;
  }

  @Transactional(noRollbackFor = FasException.class)
  @Retryable(include = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public BlockingResultsDto<CreateDbArrestResp> createDb(CreateDbArrestReq createDbArrestReq) {
    CreateDbArrestReqData data = createDbArrestReq.getData();
    UUID productInstanceId = UUID.fromString(data.getId());
    String ownerId = data.getProductOwner().getId();
    ProductInstanceEntity productInstance = jooqProductInstanceRepository.findById(productInstanceId)
        .orElseThrow(() -> new BusinessServiceException(E1600));
    if (productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      throw new BusinessServiceException(E1629);
    }
    BlockingResultsDto<CreateDbArrestResp> createDbResultsDto = createProductDbService.createDb(data, productInstance);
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
      log.info("TODO");
    }
  }

  @Transactional(noRollbackFor = FasException.class)
  @Retryable(include = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public BlockingResultsDto<CancelResp> cancel(CancelReq cancelReq) {
    CancelReqData data = cancelReq.getData();
    UUID productInstanceId = UUID.fromString(data.getId());
    String ownerId = data.getProductOwner().getId();
    ProductInstanceEntity productInstance = jooqProductInstanceRepository.findById(productInstanceId)
        .orElseThrow(() -> new BusinessServiceException(E1600));
    if (productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      throw new BusinessServiceException(E1629);
    }
    BlockingResultsDto<CancelResp> cancelResp = blockingService.cancelRequest(cancelReq, productInstance);
    if (!productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      postProcessing(productInstance, data.getProductInstanceBlock().getId(), ownerId);
    }
    return cancelResp;
  }

  @Transactional(noRollbackFor = FasException.class)
  @Retryable(include = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public BlockingResultsDto<ChangeResp> change(ChangeReq changeReqDto) {
    ChangeReqData data = changeReqDto.getData();
    UUID productInstanceId = UUID.fromString(data.getId());
    String ownerId = data.getProductOwner().getId();
    ProductInstanceEntity productInstance = jooqProductInstanceRepository.findById(productInstanceId)
        .orElseThrow(() -> new BusinessServiceException(E1600));
    if (productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      throw new BusinessServiceException(E1629);
    }
    BlockingResultsDto<ChangeResp> blockingResultsDto = blockingService.change(changeReqDto, productInstance);
    postProcessing(productInstance, data.getProductInstanceBlock().getId(), ownerId);
    return blockingResultsDto;
  }

  @Transactional(noRollbackFor = FasException.class)
  @Retryable(include = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public BlockingResultsDto<SuspensionCourtBankruptResp> court(CourtReq courtReq) {
    SuspensionCourtBankruptReqData data = courtReq.getData();
    UUID productInstanceId = UUID.fromString(data.getId());
    String ownerId = data.getProductOwner().getId();
    ProductInstanceEntity productInstance = jooqProductInstanceRepository.findById(productInstanceId)
        .orElseThrow(() -> new BusinessServiceException(E1600));
    if (productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      throw new BusinessServiceException(E1629);
    }
    BlockingResultsDto<SuspensionCourtBankruptResp> courtResp =
        blockingService.suspensionCourtBankruptRequest(data, productInstance, COURT_VALID_BLOCK_TYPES);
    if (!productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      postProcessing(productInstance, data.getProductInstanceBlock().getId(), ownerId);
    }
    return courtResp;
  }

  @Transactional(noRollbackFor = FasException.class)
  @Retryable(include = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public BlockingResultsDto<SuspensionCourtBankruptResp> suspension(SuspensionReq suspensionReq) {
    SuspensionCourtBankruptReqData data = suspensionReq.getData();
    UUID productInstanceId = UUID.fromString(data.getId());
    String ownerId = data.getProductOwner().getId();
    ProductInstanceEntity productInstance = jooqProductInstanceRepository.findById(productInstanceId)
        .orElseThrow(() -> new BusinessServiceException(E1600));
    if (productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      throw new BusinessServiceException(E1629);
    }
    BlockingResultsDto<SuspensionCourtBankruptResp> suspensionResp =
        blockingService.suspensionCourtBankruptRequest(data, productInstance, SUSPENSION_VALID_BLOCK_TYPES);
    if (!productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      postProcessing(productInstance, data.getProductInstanceBlock().getId(), ownerId);
    }
    return suspensionResp;
  }

  @Transactional(noRollbackFor = FasException.class)
  @Retryable(include = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public BlockingResultsDto<SuspensionCourtBankruptResp> bankrupt(BankruptReq bankruptReq) {
    SuspensionCourtBankruptReqData data = bankruptReq.getData();
    UUID productInstanceId = UUID.fromString(data.getId());
    String ownerId = data.getProductOwner().getId();
    ProductInstanceEntity productInstance = jooqProductInstanceRepository.findById(productInstanceId)
        .orElseThrow(() -> new BusinessServiceException(E1600));
    if (productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      throw new BusinessServiceException(E1629);
    }
    BlockingResultsDto<SuspensionCourtBankruptResp> bankruptResp =
        blockingService.suspensionCourtBankruptRequest(data, productInstance, BANKRUPT_VALID_BLOCK_TYPES);
    if (!productInstance.getStatus().equals(InstanceStatus.CLOSED)) {
      postProcessing(productInstance, data.getProductInstanceBlock().getId(), ownerId);
    }
    return bankruptResp;
  }
}
