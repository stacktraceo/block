package ru.vtb.ppsa.block.base;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Schema(name = "OperationDirection")
@Getter
@RequiredArgsConstructor
public enum OperationDirectionDto {

  INC("increase"),
  DEC("decrease"),
  NOT("not");
  private final String fullName;
}
