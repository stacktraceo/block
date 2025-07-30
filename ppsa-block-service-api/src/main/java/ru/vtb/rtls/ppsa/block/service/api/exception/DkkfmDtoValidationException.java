package ru.vtb.rtls.ppsa.block.service.api.exception;

public class DkkfmDtoValidationException extends RuntimeException {

  public DkkfmDtoValidationException(String flkErrors) {
    super(flkErrors);
  }
}
