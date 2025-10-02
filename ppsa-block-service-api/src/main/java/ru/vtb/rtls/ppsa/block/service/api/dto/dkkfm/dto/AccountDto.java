package ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.enums.ResponseResultType;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AccountDto {

  @NotNull
  @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
  private String clientId;

  @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
  private String systemName;

  @NotNull
  private String systemCode;

  @NotNull
  private String accountNumber;

  private ResponseResultType blockResult;

  private String errorDescription;
}
