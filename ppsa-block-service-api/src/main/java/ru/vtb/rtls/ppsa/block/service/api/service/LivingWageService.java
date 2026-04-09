package ru.vtb.rtls.ppsa.block.service.api.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.vtb.ppsa.block.model.dto.livingwage.cancel.CancelRequestDataDto;
import ru.vtb.ppsa.block.model.dto.livingwage.create.CreateRequestDataDto;
import ru.vtb.ppsa.block.model.dto.livingwage.recalculation.ConditionRecalculationDto;
import ru.vtb.rtls.ppsa.api.generator.exception.PpsaBusinessException;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;
import ru.vtb.rtls.ppsa.block.service.api.exception.RequestDuplicateException;
import ru.vtb.rtls.ppsa.block.service.api.listener.event.LivingWagePostProcessingEvent;
import ru.vtb.rtls.ppsa.block.service.api.repository.ProductInstanceBlockFlagsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.ProductInstanceConditionsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.ProductInstanceRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.RegistersRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.projection.ProductInstanceConditionProjection;
import ru.vtb.rtls.ppsa.block.service.api.repository.projection.ProductInstanceFlagProjection;
import ru.vtb.rtls.ppsa.block.service.api.utils.Constants.CurrencyCodes;
import ru.vtb.rtls.ppsa.dbmodel.EtagService;
import ru.vtb.rtls.ppsa.dbmodel.enums.ConditionStatus;
import ru.vtb.rtls.ppsa.dbmodel.enums.ConditionType;
import ru.vtb.rtls.ppsa.dbmodel.enums.InstanceStatus;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceConditionsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E1600;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E1604;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E1605;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E1606;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E1629;
import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E2000;
import static ru.vtb.rtls.ppsa.generated.jooq.Tables.PRODUCT_INSTANCE;
import static ru.vtb.rtls.ppsa.generated.jooq.Tables.REGISTERS;

@Slf4j
@Service
@RequiredArgsConstructor
public class LivingWageService {

  private final ProductInstanceRepository productInstanceRepository;
  private final ProductInstanceBlockFlagsRepository blockFlagsRepository;
  private final RegistersRepository registersRepository;
  private final ProductInstanceConditionsRepository conditionsRepository;
  private final TimeService timeService;
  private final ApplicationEventPublisher eventPublisher;
  private final EtagService etagService;

  @Transactional
  @Retryable(retryFor = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public void createLw(CreateRequestDataDto requestDto, UUID messageId, String mdmId) {
    final UUID productInstanceId = UUID.fromString(requestDto.getId());
    final Instant now = timeService.getCurrentInstant();

    getWithLockAndValidateProduct(productInstanceId);

    if (conditionsRepository.existsByProductAndMessageId(productInstanceId, messageId)) {
      throw new RequestDuplicateException();
    }

    ProductInstanceFlagProjection productInstancesFlag = blockFlagsRepository.findProjByProduct(productInstanceId)
        .orElseThrow(() -> new PpsaBusinessException(E1604));
    if (!Boolean.TRUE.equals(productInstancesFlag.f229())) {
      throw new PpsaBusinessException(E1604);
    }

    String currencyIsoLat3 = registersRepository.findCurrencyIsoLat3ByProduct(productInstanceId)
        .orElseThrow(() -> new RuntimeException("Currency not found"));
    if (!CurrencyCodes.RUB.equalsIgnoreCase(currencyIsoLat3)) {
      throw new PpsaBusinessException(E1605);
    }

    conditionsRepository.updateEndDateByProductAndConditionType(productInstanceId, ConditionType.LWBASE, now);

    ProductInstanceConditionsEntity condition = new ProductInstanceConditionsEntity();
    condition.setProductInstanceId(productInstanceId);
    condition.setType(ConditionType.LWBASE);
    condition.setStartDate(now);
    condition.setAmount(requestDto.getProductInstanceBlock().getLwBase());
    condition.setStatus(ConditionStatus.CREATED);
    condition.setMessageId(messageId);
    condition.setUpdateTime(now);
    ProductInstanceConditionsEntity savedCondition = conditionsRepository.save(condition);
    etagService.updateWithEtag(productInstanceId, List.of(PRODUCT_INSTANCE, REGISTERS));
    eventPublisher.publishEvent(new LivingWagePostProcessingEvent(productInstanceId, savedCondition.getId(), mdmId, false));
    log.info("ПМ установлен");
  }

  @Transactional
  @Retryable(retryFor = PessimisticLockingFailureException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000))
  public void cancelLw(CancelRequestDataDto requestDto, UUID messageId, String mdmId) {
    final UUID productInstanceId = UUID.fromString(requestDto.getId());
    final Instant now = timeService.getCurrentInstant();

    getWithLockAndValidateProduct(productInstanceId);

    if (conditionsRepository.existsByProductAndMessageId(productInstanceId, messageId)) {
      throw new RequestDuplicateException();
    }

    if (conditionsRepository.countByProductAndConditionType(productInstanceId, ConditionType.LWBASE) < 1) {
      throw new PpsaBusinessException(E1606);
    }
    conditionsRepository.updateEndDateByProductAndConditionType(productInstanceId, ConditionType.LWBASE, now);
    ProductInstanceConditionProjection condition =
        conditionsRepository.findLastProjByProductAndConditionType(productInstanceId, ConditionType.LWBASE)
            .orElseThrow(() -> new PpsaBusinessException(E1606));
    conditionsRepository.updateStatusById(condition.id(), ConditionStatus.CREATED);

    etagService.updateWithEtag(productInstanceId, List.of(PRODUCT_INSTANCE, REGISTERS));
    eventPublisher.publishEvent(new LivingWagePostProcessingEvent(productInstanceId, condition.id(), mdmId, false));
    log.info("ПМ отменен");
  }

  @Transactional
  public void recalculations(ConditionRecalculationDto requestDto) {
    UUID conditionId = requestDto.conditionId();
    ProductInstanceConditionProjection condition = conditionsRepository.findByProjById(conditionId)
        .orElseThrow(() ->
            new PpsaBusinessException("Пересчет невозможен, запись не найдена. Детали: conditionId [%s]"
                .formatted(conditionId)));
    if (condition.status() == ConditionStatus.EXECUTED) {
      return;
    }
    if (condition.status() != ConditionStatus.CREATED && condition.status() != ConditionStatus.UPDATED) {
      throw new PpsaBusinessException("Пересчет невозможен, неверный статус записи. Детали: conditionId [%s]"
          .formatted(conditionId));
    }

    etagService.updateWithEtag(condition.productInstanceId(), List.of(PRODUCT_INSTANCE, REGISTERS));
    eventPublisher.publishEvent(new LivingWagePostProcessingEvent(condition.productInstanceId(), condition.id(), null, false));
    log.info("ПМ пересчитан");
  }

  @Transactional
  public void monthRecalculation(ConditionRecalculationDto requestDto) {
    UUID conditionId = requestDto.conditionId();
    ProductInstanceConditionProjection condition = conditionsRepository.findByProjById(conditionId)
        .orElseThrow(() ->
            new PpsaBusinessException("Пересчет невозможен, запись не найдена. Детали: conditionId [%s]"
                .formatted(conditionId)));
    if (condition.status() == ConditionStatus.CREATED || condition.status() == ConditionStatus.UPDATED) {
      return;
    }
    if (condition.status() != ConditionStatus.EXECUTED) {
      throw new PpsaBusinessException("Пересчет невозможен, неверный статус записи. Детали: conditionId [%s]"
          .formatted(conditionId));
    }
    conditionsRepository.updateStatusById(conditionId, ConditionStatus.UPDATED);

    etagService.updateWithEtag(condition.productInstanceId(), List.of(PRODUCT_INSTANCE, REGISTERS));
    eventPublisher.publishEvent(new LivingWagePostProcessingEvent(condition.productInstanceId(), condition.id(), null, true));
    log.info("ПМ пересчитан");
  }

  private void getWithLockAndValidateProduct(UUID productInstanceId) {
    ProductInstanceEntity productInstance = productInstanceRepository.findByIdWithLock(productInstanceId)
        .orElseThrow(() -> new PpsaBusinessException(E1600));

    if (productInstance.getStatus().equals(InstanceStatus.RSGM_ACTIVATED)) {
      throw new PpsaBusinessException(E2000);
    }
    if (!productInstance.getStatus().equals(InstanceStatus.ACTIVATED)) {
      throw new PpsaBusinessException(E1629);
    }
  }
}
