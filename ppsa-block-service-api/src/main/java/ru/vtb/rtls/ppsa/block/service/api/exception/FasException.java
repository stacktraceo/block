package ru.vtb.rtls.ppsa.block.service.api.exception;

import jakarta.validation.constraints.NotNull;
import ru.vtb.rtls.ppsa.block.service.api.utils.ErrorCode;

public class FasException extends BusinessServiceException {
  public FasException(@NotNull ErrorCode errorCode) {
    super(errorCode);
  }
}
