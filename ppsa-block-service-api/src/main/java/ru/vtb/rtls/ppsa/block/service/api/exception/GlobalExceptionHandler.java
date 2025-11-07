package ru.vtb.rtls.ppsa.block.service.api.exception;

import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import ru.vtb.ppsa.block.BaseResponse;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;
import ru.vtb.rtls.ppsa.observability.exception.BusinessServiceException;

import java.util.UUID;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

  private static final String GENERATOR = "ppsa-block";
  private final TimeService timeService;

  private String generateEid() {
    return UUID.randomUUID().toString();
  }

  @ExceptionHandler(BusinessServiceException.class)
  @ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
  @ResponseBody
  public BaseResponse<Void> handleBusinessException(BusinessServiceException ex) {
    return buildError(ex);
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  @ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
  @ResponseBody
  public BaseResponse<Void> handleValidation(MethodArgumentNotValidException ex) {
    String message = ex.getBindingResult().getFieldErrors().stream()
        .map(err -> String.format("Поле [%s]: %s", err.getField(), err.getDefaultMessage()))
        .collect(Collectors.joining("; "));

    BusinessServiceException wrapped = new BusinessServiceException(CustomBusinessError.E800, ": " + message);
    return handleBusinessException(wrapped);
  }

  @ExceptionHandler(ConstraintViolationException.class)
  @ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
  @ResponseBody
  public BaseResponse<Void> handleConstraintViolation(ConstraintViolationException ex) {
    BusinessServiceException wrapped = new BusinessServiceException(CustomBusinessError.E800, ": " + ex.getMessage());
    return handleBusinessException(wrapped);
  }

  @ExceptionHandler(Exception.class)
  @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
  @ResponseBody
  public BaseResponse<Void> handleAny(Exception ex) {
    return buildError("Ошибка при попытке выполнения продуктовой операции: " + ex.getMessage(), "500", ex);
  }

  private BaseResponse<Void> buildError(String message, String bcode, Exception ex) {
    String eid = generateEid();
    log.error("Необработанное исключение: код={}, сообщение={}, eid={}", bcode, message, eid, ex);
    return new BaseResponse<>(null, BaseResponse.Status.builder()
        .message(message)
        .bcode(bcode)
        .timestamp(timeService.toOffsetDateTime(timeService.getCurrentInstant()))
        .eid(eid)
        .generator(GENERATOR)
        .build());
  }

  private BaseResponse<Void> buildError(BusinessServiceException ex) {
    String eid = generateEid();
    log.info("Бизнес-исключение: код={}, сообщение={}, eid={}", ex.getBusinessCode(), ex.getMessage(), eid);
    return new BaseResponse<>(null, BaseResponse.Status.builder()
        .message(ex.getMessage())
        .bcode(String.valueOf(ex.getBusinessCode()))
        .timestamp(timeService.toOffsetDateTime(timeService.getCurrentInstant()))
        .eid(eid)
        .generator(GENERATOR)
        .build());
  }
}
