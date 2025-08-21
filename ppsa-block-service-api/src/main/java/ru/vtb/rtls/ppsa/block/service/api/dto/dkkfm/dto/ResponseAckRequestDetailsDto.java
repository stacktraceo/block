package ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.enums.ResponseResultType;

@Getter
@Setter
public class ResponseAckRequestDetailsDto {

  private String responseId;
  @NotNull
  private ResponseResultType techResponse;

  private String errorDescription;
}
