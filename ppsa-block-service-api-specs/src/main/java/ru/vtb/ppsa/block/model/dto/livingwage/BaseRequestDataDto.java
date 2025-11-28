package ru.vtb.ppsa.block.model.dto.livingwage;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BaseRequestDataDto {

  @JsonProperty("id")
  @Schema(
      description = "Идентификатор экземпляра банковского продукта.",
      type = "string",
      pattern = "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$",
      maxLength = 36,
      example = "7fd221f8-4db0-4284-b273-fdb11f075422"
  )
  @NotBlank
  private String id;

  @JsonProperty("system")
  @Schema(
      description = "Идентификационный код мастер системы из РИС.",
      pattern = "^[a-zA-Z]{3,4}$",
      maxLength = 4,
      example = "PPSA"
  )
  @NotBlank
  private String system;

  @JsonProperty("productOwner")
  @Schema(description = "Данные о владельце продукта")
  @Valid
  @NotNull
  private ProductOwnerDto productOwner;

}
