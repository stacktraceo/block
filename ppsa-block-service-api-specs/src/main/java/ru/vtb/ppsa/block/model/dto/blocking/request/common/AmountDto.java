package ru.vtb.ppsa.block.model.dto.blocking.request.common;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class AmountDto {
  @JsonProperty("value")
  @Digits(integer = 15, fraction = 2)
  @DecimalMin(value = "0.00", inclusive = true)
  @DecimalMax(value = "999999999999999.99", inclusive = true)
  @NotNull
  private BigDecimal value;

  @JsonProperty("currency")
  @Size(max = 3)
  @NotBlank
  private String currency;
}
