package ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum BlockType {
  /**
   * Жесткая блокировка по дебету (уммт).
   */
  HARDDT,
  /**
   * Жесткая блокировка по дебету и кредиту (уммт).
   */
  HARDDTCT,
  /**
   * Мягкая блокировка по дебету (фин мониторинг).
   */
  SOFTDT,
  /**
   * Мягкая блокировка по дебету и кредиту (фин мониторинг).
   */
  SOFTDTCT,
  /**
   * ЗСК блокировка по дебету (Знай Своего Клиента).
   */
  KYCDT,
  /**
   * ЗСК блокировка по дебету и кредиту (Знай Своего Клиента).
   */
  KYCDTCT,
  /**
   * Блокировка по дебету на сумму.
   */
  BLOCK_SUM_DT
}
