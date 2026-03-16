package ru.vtb.rtls.ppsa.block.service.api.listener;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;
import ru.vtb.rtls.ppsa.block.service.api.listener.event.LivingWagePostProcessingEvent;
import ru.vtb.rtls.ppsa.block.service.api.repository.ProductInstanceBlockFlagsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.ProductInstanceConditionsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.RegisterValueRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.RegistersRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.projection.ProductInstanceFlagProjection;
import ru.vtb.rtls.ppsa.block.service.api.repository.projection.RegisterProjection;
import ru.vtb.rtls.ppsa.block.service.api.service.StreamingService;
import ru.vtb.rtls.ppsa.calcbalance.model.dto.AvailableBalanceDto;
import ru.vtb.rtls.ppsa.calcbalance.service.CalcBalanceBalanceAvailableService;
import ru.vtb.rtls.ppsa.calcbalance.service.CalcBalanceHeldAmountService;
import ru.vtb.rtls.ppsa.calcbalance.service.CalcBalanceLivingWageService;
import ru.vtb.rtls.ppsa.dbmodel.enums.BalanceTypeValues;
import ru.vtb.rtls.ppsa.dbmodel.enums.ConditionStatus;
import ru.vtb.rtls.ppsa.dbmodel.enums.RecordStatus;
import ru.vtb.rtls.ppsa.dbmodel.enums.SubAccountTypeValues;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceConditionsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegisterValuesEntity;
import ru.vtb.rtls.ppsa.observability.metrics.core.api.CounterProcessor;
import ru.vtb.rtls.ppsa.observability.metrics.core.helpers.CounterPattern;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static ru.vtb.rtls.ppsa.block.service.api.metric.CustomMetrics.LW_BALANCE_AVAILABLE_ERROR;
import static ru.vtb.rtls.ppsa.block.service.api.metric.CustomMetrics.LW_BALANCE_AVAILABLE_SUCCESS;
import static ru.vtb.rtls.ppsa.block.service.api.metric.CustomMetrics.LW_MODIFY_ERROR;
import static ru.vtb.rtls.ppsa.block.service.api.metric.CustomMetrics.LW_MODIFY_SUCCESS;
import static ru.vtb.rtls.ppsa.observability.log.util.MdcKeys.MDM_ID;
import static ru.vtb.rtls.ppsa.observability.log.util.MdcKeys.PI_ID;

@SuppressFBWarnings("THROWS_METHOD_THROWS_RUNTIMEEXCEPTION")
@Slf4j
@Component
@RequiredArgsConstructor
public class LivingWagePostProcessingListener {

  private final ProductInstanceBlockFlagsRepository blockFlagsRepository;
  private final RegistersRepository registersRepository;
  private final RegisterValueRepository registerValueRepository;
  private final TimeService timeService;
  private final CalcBalanceLivingWageService balanceLivingWageService;
  private final CalcBalanceBalanceAvailableService balanceAvailableService;
  private final CalcBalanceHeldAmountService balanceHeldAmountService;
  private final ProductInstanceConditionsRepository conditionsRepository;
  private final StreamingService streamingService;
  private final TransactionTemplate transactionTemplate;
  @Autowired(required = false)
  private final CounterProcessor counterProcessor;

  @Async
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void handleActivation(LivingWagePostProcessingEvent postProcessingEvent) {
    final UUID productInstanceId = postProcessingEvent.productInstanceId();
    final UUID conditionId = postProcessingEvent.conditionId();
    boolean recalculationFirstDayOfMonth = postProcessingEvent.recalculationFirstDayOfMonth();
    final Instant now = timeService.getCurrentInstant();
    MDC.put(PI_ID, productInstanceId.toString());
    if (postProcessingEvent.mdmId() != null) {
      MDC.put(MDM_ID, postProcessingEvent.mdmId());
    }

    transactionTemplate.executeWithoutResult(status -> {
          try {
            log.info("Вызов постобработки. ConditionId [{}]", conditionId);
            if (recalculationFirstDayOfMonth) {
              balanceHeldAmountService.calcHeldAmountOnFirstDayOfMonth(productInstanceId);
            } else {
              balanceLivingWageService.modifyLivingWage(conditionId, false);
            }

            incrementMetric(LW_MODIFY_SUCCESS);
            log.info("Вызов постобработки окончен. ConditionId [{}]", conditionId);
          } catch (RuntimeException e) {
            log.info("Вызов постобработки завершился ошибкой. ConditionId [{}]. Ошибка{}", conditionId, e.getMessage(), e);
            incrementMetric(LW_MODIFY_ERROR);
            throw e;
          }

          ProductInstanceFlagProjection productInstanceFlag = blockFlagsRepository.findProjByProduct(productInstanceId)
              .orElseThrow(() -> new RuntimeException("Flag not found"));

          Optional<RegisterProjection> subRegisterOptional = registersRepository.findSubRegisterProjByProductAndType(
              productInstanceId, SubAccountTypeValues.BLOCKED_SUMM);
          if (subRegisterOptional.isPresent()) {
            RegisterProjection subRegister = subRegisterOptional.get();
            RegisterValuesEntity subRegisterValue = registerValueRepository.findByRegisterIdAndBusinessDayNow(
                subRegister.id(), BalanceTypeValues.AVAILABLE);
            if (subRegisterValue != null) {
              subRegisterValue.setValue(productInstanceFlag.heldBalance());
              subRegisterValue.setCalculationTime(now);
              registerValueRepository.update(subRegisterValue);
            } else if (subRegister.endDate() == null) {
              subRegisterValue = new RegisterValuesEntity();
              subRegisterValue.setRecordStatus(RecordStatus.CREATED);
              subRegisterValue.setProductInstanceId(productInstanceId);
              subRegisterValue.setRegisterId(subRegister.id());
              subRegisterValue.setType(BalanceTypeValues.AVAILABLE);
              subRegisterValue.setValue(productInstanceFlag.heldBalance());
              subRegisterValue.setBusinessDay(timeService.getCurrentDate());
              subRegisterValue.setCalculationTime(now);
              registerValueRepository.save(subRegisterValue);
            }
          }

          BigDecimal balance;
          try {
            log.info("Вызов расчета ДО.");
            balance = balanceAvailableService.calcBalanceAvailable(
                AvailableBalanceDto.builder().productInstanceId(productInstanceId).build());
            incrementMetric(LW_BALANCE_AVAILABLE_SUCCESS);
            log.info("Вызов расчета ДО окончен. Сумма ДО [{}]", balance);
          } catch (RuntimeException e) {
            log.info("Вызов расчета ДО завершился ошибкой. Ошибка{}", e.getMessage(), e);
            incrementMetric(LW_BALANCE_AVAILABLE_ERROR);
            throw e;
          }

          UUID registerId = registersRepository.findRegisterIdByProduct(productInstanceId)
              .orElseThrow(() -> new RuntimeException("Register not found"));

          RegisterValuesEntity registerValue = registerValueRepository.findByRegisterIdAndBusinessDayNow(
              registerId, BalanceTypeValues.AVAILABLE);
          if (registerValue != null) {
            registerValue.setValue(balance);
            registerValue.setCalculationTime(now);
            registerValueRepository.update(registerValue);
          } else {
            registerValue = new RegisterValuesEntity();
            registerValue.setRecordStatus(RecordStatus.CREATED);
            registerValue.setProductInstanceId(productInstanceId);
            registerValue.setRegisterId(registerId);
            registerValue.setType(BalanceTypeValues.AVAILABLE);
            registerValue.setValue(balance);
            registerValue.setBusinessDay(timeService.getCurrentDate());
            registerValue.setCalculationTime(now);
            registerValueRepository.save(registerValue);
          }
        }
    );

    ProductInstanceConditionsEntity condition = conditionsRepository.findById(conditionId)
        .orElseThrow(() -> new RuntimeException("Condition not found"));

    try {
      streamingService.streamLw(productInstanceId, condition);
      updateStatus(conditionId, ConditionStatus.EXECUTED);
    } catch (RuntimeException e) {
      log.error("Ошибка формирования или отправки сообщения для стриминга. {}", e.getMessage(), e);
      updateStatus(conditionId, ConditionStatus.ERROR);
    }
  }

  private void updateStatus(UUID conditionId, ConditionStatus conditionStatus) {
    transactionTemplate.executeWithoutResult(status ->
        conditionsRepository.updateStatusById(conditionId, conditionStatus));
  }

  private void incrementMetric(CounterPattern pattern) {
    if (counterProcessor != null) {
      counterProcessor.increment(pattern);
    }
  }

}
