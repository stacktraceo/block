package ru.vtb.rtls.ppsa.block.service.api.facade;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.vtb.ppsa.block.model.dto.livingwage.cancel.CancelRequestDataDto;
import ru.vtb.ppsa.block.model.dto.livingwage.create.CreateRequestDataDto;
import ru.vtb.ppsa.block.model.dto.livingwage.recalculation.ConditionRecalculationDto;
import ru.vtb.rtls.ppsa.block.service.api.service.LivingWageService;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class LivingWageFacade {

  private final LivingWageService livingWageService;

  public void createLw(CreateRequestDataDto requestDto, UUID messageId, String mdmId) {
    log.debug("# Начало создания ПМ");
    livingWageService.createLw(requestDto, messageId, mdmId);
    log.debug("# Создание ПМ окончено");
  }

  public void cancelLw(CancelRequestDataDto requestDto, UUID messageId, String mdmId) {
    log.debug("# Начало отмены ПМ");
    livingWageService.cancelLw(requestDto, messageId, mdmId);
    log.debug("# Отмена ПМ окончена");
  }

  public void recalculations(ConditionRecalculationDto requestDto) {
    log.debug("# Начало пересчета ПМ");
    livingWageService.recalculations(requestDto);
    log.debug("# Пересчет ПМ окончен");
  }

  public void monthRecalculation(ConditionRecalculationDto requestDto) {
    log.debug("# Начало ежемесячного пересчета ПМ");
    livingWageService.monthRecalculation(requestDto);
    log.debug("# Ежемесячный пересчет ПМ окончен");
  }

}
