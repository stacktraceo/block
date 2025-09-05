package ru.vtb.ppsa.block.model.dto.blocking.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Builder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AmountResponseDto {
  @JsonProperty("value")
  @NotNull
  @Digits(integer = 15, fraction = 2)
  @DecimalMin(value = "0.0", inclusive = false)
  @DecimalMax(value = "2147483647.00", inclusive = false)
  BigDecimal value;

  @JsonProperty("currency")
  @NotBlank
  @Size(max = 3)
  String currency;
}
