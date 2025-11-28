package ru.vtb.ppsa.block.model.dto.livingwage.create;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductInstanceBlockDto {

  @Schema(
      description = "Сумма ПМ",
      requiredMode = Schema.RequiredMode.REQUIRED,
      minimum = "0",
      maximum = "999999999999999"
  )
  @NotNull
  private BigDecimal lwBase;

}
