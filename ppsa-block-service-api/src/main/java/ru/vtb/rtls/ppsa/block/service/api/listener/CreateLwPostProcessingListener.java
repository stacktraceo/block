package ru.vtb.rtls.ppsa.block.service.api.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;
import ru.vtb.rtls.ppsa.block.service.api.listener.event.CreateLwPostProcessingEvent;
import ru.vtb.rtls.ppsa.block.service.api.repository.ProductInstanceBlockFlagsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.ProductInstanceConditionsRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.RegisterValueRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.RegistersRepository;
import ru.vtb.rtls.ppsa.block.service.api.repository.projection.ProductInstanceFlagProjection;
import ru.vtb.rtls.ppsa.block.service.api.repository.projection.RegisterProjection;
import ru.vtb.rtls.ppsa.block.service.api.service.StreamingService;
import ru.vtb.rtls.ppsa.calcbalance.model.dto.AvailableBalanceDto;
import ru.vtb.rtls.ppsa.calcbalance.service.CalcBalanceBalanceAvailableService;
import ru.vtb.rtls.ppsa.calcbalance.service.CalcBalanceLivingWageService;
import ru.vtb.rtls.ppsa.dbmodel.enums.BalanceTypeValues;
import ru.vtb.rtls.ppsa.dbmodel.enums.ConditionStatus;
import ru.vtb.rtls.ppsa.dbmodel.enums.RecordStatus;
import ru.vtb.rtls.ppsa.dbmodel.enums.SubAccountTypeValues;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceConditionsEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.RegisterValuesEntity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class CreateLwPostProcessingListener {

  private final ProductInstanceBlockFlagsRepository blockFlagsRepository;
  private final RegistersRepository registersRepository;
  private final RegisterValueRepository registerValueRepository;
  private final TimeService timeService;
  private final CalcBalanceLivingWageService balanceLivingWageService;
  private final CalcBalanceBalanceAvailableService balanceAvailableService;
  private final ProductInstanceConditionsRepository conditionsRepository;
  private final StreamingService streamingService;

  @Async
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void handleActivation(CreateLwPostProcessingEvent postProcessingEvent) {
    UUID productInstanceId = postProcessingEvent.productInstanceId();
    UUID conditionId = postProcessingEvent.conditionId();
    Instant now = timeService.getCurrentInstant();

    balanceLivingWageService.modifyLivingWage(conditionId, false);

    ProductInstanceFlagProjection productInstanceFlag = blockFlagsRepository.findProjByProduct(productInstanceId)
        .orElseThrow(() -> new RuntimeException("Flag not found"));

    RegisterProjection subRegister = registersRepository.findSubRegisterProjByProductAndType(
            productInstanceId, SubAccountTypeValues.BLOCKED_SUMM)
        .orElseThrow(() -> new RuntimeException("SubRegister not found"));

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

    BigDecimal balance = balanceAvailableService.calcBalanceAvailable(
        AvailableBalanceDto.builder().productInstanceId(productInstanceId).build());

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

    ProductInstanceConditionsEntity condition = conditionsRepository.findById(conditionId)
        .orElseThrow(() -> new RuntimeException("Condition not found"));

    try {
      streamingService.streamLw(productInstanceId, condition);
      condition.setStatus(ConditionStatus.EXECUTED);
    } catch (RuntimeException e) {
      log.error("Ошибка формирования или отправки сообщения для стриминга. {}", e.getMessage(), e);
      condition.setStatus(ConditionStatus.ERROR);
    }

    conditionsRepository.update(condition);
  }

}
