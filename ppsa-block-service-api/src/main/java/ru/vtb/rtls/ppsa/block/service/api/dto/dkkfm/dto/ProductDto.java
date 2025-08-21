package ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.enums.ResponseResultType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProductDto {

  @NotEmpty
  private String blockId;

  @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
  private String clientId;

  @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
  private String systemName;

  private String systemCode;

  private String productType;

  private Instant productDate;

  private BigDecimal currencyAmount;

  private Instant transactionLastDate;

  private String transactionFilial;

  private String currencyCode;

  @JsonProperty("infoCB")
  private String infoCb;

  private String accountNumber;

  private String accountId;

  @NotNull
  private UUID productId;

  private String productNumber;

  private Instant blockDate;

  private ResponseResultType blockResult;

  private String errorDescription;
}
