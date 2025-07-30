package ru.vtb.rtls.ppsa.block.service.api.exception;

import jakarta.validation.constraints.NotNull;
import lombok.Generated;
import ru.vtb.rtls.ppsa.block.service.api.utils.ErrorCode;

public class BusinessServiceException extends RuntimeException {
  private final Integer businessCode;
  private final String details;
  private final Object[] args;

  public BusinessServiceException(@NotNull ErrorCode errorCode) {
    this(errorCode, (String) null);
  }

  public BusinessServiceException(@NotNull ErrorCode errorCode, Object... args) {
    this(errorCode, (String) null, args);
  }

  public BusinessServiceException(@NotNull ErrorCode errorCode, String details) {
    this(errorCode, details, (Object) null);
  }

  public BusinessServiceException(@NotNull ErrorCode errorCode, String details, Object... args) {
    this(errorCode.code(), errorCode.message(), details, args);
  }

  public BusinessServiceException(int businessCode, String message) {
    this(businessCode, message, (String) null, (Object) null);
  }

  public BusinessServiceException(int businessCode, String message, String details) {
    this(businessCode, message, details, (Object) null);
  }

  public BusinessServiceException(int businessCode, String message, String details, Object... args) {
    super(message, (Throwable) null);
    this.businessCode = businessCode;
    this.details = details;
    this.args = args;
  }

  public String getMessage() {
    String msg = this.getFormattedMessage();
    if (this.details != null) {
      msg = msg + this.details;
    }

    return msg;
  }

  public String getFormattedMessage() {
    String msg = super.getMessage();
    if (msg != null && this.args != null && this.args.length > 0) {
      msg = msg.formatted(this.args);
    }

    return msg;
  }

  @Generated
  public Integer getBusinessCode() {
    return this.businessCode;
  }

  @Generated
  public String getDetails() {
    return this.details;
  }

  @Generated
  public Object[] getArgs() {
    return this.args;
  }
}
