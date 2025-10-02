package ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.enums.BlockType;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.enums.RequestType;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
public class RequestDetailsDto {

  @NotNull
  private String requestId;

  @NotNull
  private Instant requestDate;

  private String caseId;

  private String clientId;

  @JsonProperty("clientINN")
  private Integer clientInn;

  private String employeeName;

  private String employeePosition;

  private String employeeDepartment;

  @NotNull
  private RequestType requestType;

  @NotNull
  private BlockType typeBlockLine;

  private BigDecimal blockAmount;

  private String blockReason;
}
