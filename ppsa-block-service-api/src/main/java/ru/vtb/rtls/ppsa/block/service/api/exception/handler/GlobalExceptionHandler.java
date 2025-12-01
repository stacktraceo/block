package ru.vtb.rtls.ppsa.block.service.api.exception.handler;

import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import ru.vtb.ppsa.block.model.dto.BaseResponseDto;
import ru.vtb.rtls.ppsa.api.generator.exception.PpsaBusinessException;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;

import java.util.UUID;
import java.util.stream.Collectors;

import static ru.vtb.rtls.ppsa.block.service.api.exception.BlockErrorCode.E800;
import static ru.vtb.rtls.ppsa.observability.log.util.MdcKeys.PI_ID;

@RequiredArgsConstructor
@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

  private static final String GENERATOR = "ppsa-block";

  private final TimeService timeService;

  private String generateEid() {
    return UUID.randomUUID().toString();
  }

  @ExceptionHandler(PpsaBusinessException.class)
  @ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
  @ResponseBody
  public BaseResponseDto<Void> handleBusinessException(PpsaBusinessException ex) {
    return buildError(ex);
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  @ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
  @ResponseBody
  public BaseResponseDto<Void> handleValidation(MethodArgumentNotValidException ex) {
    String message = ex.getBindingResult().getFieldErrors().stream()
        .map(err -> String.format("Поле [%s]: %s", err.getField(), err.getDefaultMessage()))
        .collect(Collectors.joining("; "));

    PpsaBusinessException wrapped = new PpsaBusinessException(E800, ": " + message);
    return handleBusinessException(wrapped);
  }

  @ExceptionHandler(ConstraintViolationException.class)
  @ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
  @ResponseBody
  public BaseResponseDto<Void> handleConstraintViolation(ConstraintViolationException ex) {
    PpsaBusinessException wrapped = new PpsaBusinessException(E800, ": " + ex.getMessage());
    return handleBusinessException(wrapped);
  }

  @ExceptionHandler(Exception.class)
  @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
  @ResponseBody
  public BaseResponseDto<Void> handleAny(Exception ex) {
    return buildError("Ошибка при попытке выполнения продуктовой операции: " + ex.getMessage(), "500", ex);
  }

  private BaseResponseDto<Void> buildError(String message, String bcode, Exception ex) {
    String eid = generateEid();
    String piId = MDC.get(PI_ID);
    if (StringUtils.isNotBlank(piId)) {
      message = message + "; Детали: id ЭП [%s].".formatted(piId);
    }
    log.error("Необработанное исключение: код={}, сообщение={}, eid={}", bcode, message, eid, ex);

    return new BaseResponseDto<>(null, BaseResponseDto.Status.builder()
        .message(message)
        .bcode(bcode)
        .timestamp(timeService.toOffsetDateTime(timeService.getCurrentInstant()))
        .eid(eid)
        .generator(GENERATOR)
        .build());
  }

  private BaseResponseDto<Void> buildError(PpsaBusinessException ex) {
    String eid = generateEid();
    String message = ex.getMessage();
    String piId = MDC.get(PI_ID);
    if (StringUtils.isNotBlank(piId)) {
      message = message + "; Детали: id ЭП [%s].".formatted(piId);
    }
    log.info("Бизнес-исключение: код={}, сообщение={}, eid={}", ex.getErrorCode(), message, eid);
    return new BaseResponseDto<>(null, BaseResponseDto.Status.builder()
        .message(message)
        .bcode(String.valueOf(ex.getErrorCode()))
        .timestamp(timeService.toOffsetDateTime(timeService.getCurrentInstant()))
        .eid(eid)
        .generator(GENERATOR)
        .build());
  }
}
