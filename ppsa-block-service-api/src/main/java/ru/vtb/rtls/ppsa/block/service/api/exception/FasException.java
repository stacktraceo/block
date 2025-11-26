package ru.vtb.rtls.ppsa.block.service.api.exception;

import jakarta.validation.constraints.NotNull;
import ru.vtb.rtls.ppsa.api.generator.exception.PpsaBusinessException;
import ru.vtb.rtls.ppsa.api.generator.exception.base.ErrorCode;

public class FasException extends PpsaBusinessException {
  public FasException(@NotNull ErrorCode errorCode) {
    super(errorCode);
  }
}
