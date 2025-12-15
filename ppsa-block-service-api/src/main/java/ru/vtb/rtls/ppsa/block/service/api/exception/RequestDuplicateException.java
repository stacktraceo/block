package ru.vtb.rtls.ppsa.block.service.api.exception;

public class RequestDuplicateException extends RuntimeException {

  public static final String ERROR_CODE = "205";
  public static final String ERROR_MESSAGE = "Заявка уже обработана";
  
}
