package ru.vtb.ppsa.block.model.dto.blocking.request.common;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
public class CommonArrestDto extends CommonProductInstanceBlockDto {
  @Size(max = 25)
  @NotBlank
  private String type;

  @NotNull
  @Valid
  private AmountDto amount;

  @NotNull
  @Max(5)
  @Min(0)
  private Short cnt;

  private Boolean lwf;

  @Digits(integer = 1, fraction = 2)
  @DecimalMin(value = "0.00", inclusive = true)
  @DecimalMax(value = "1.00", inclusive = true)
  private BigDecimal k1;

  @Digits(integer = 1, fraction = 2)
  @DecimalMin(value = "0.00", inclusive = true)
  @DecimalMax(value = "1.00", inclusive = true)
  private BigDecimal k2;

  @Digits(integer = 1, fraction = 2)
  @DecimalMin(value = "0", inclusive = true)
  @DecimalMax(value = "1.00", inclusive = true)
  private BigDecimal k3;

  @JsonProperty("ignor229FZ")
  @NotNull
  private Boolean ignor229Fz;
}
