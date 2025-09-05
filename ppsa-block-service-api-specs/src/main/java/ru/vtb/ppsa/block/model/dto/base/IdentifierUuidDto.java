package ru.vtb.ppsa.block.model.dto.base;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@SuperBuilder
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class IdentifierUuidDto {

  @JsonProperty("id")
  @NotEmpty
  @Schema(
      type = "string",
      description = "Идентификатор",
      requiredMode = Schema.RequiredMode.REQUIRED,
      pattern = "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$",
      maxLength = 36,
      example = "7fd221f8-4db0-4284-b273-fdb11f075422"
  )
  String id;

  @JsonProperty("system")
  @NotEmpty
  @Schema(
      description = "Идентификационный код мастер системы из РИС",
      requiredMode = Schema.RequiredMode.REQUIRED,
      pattern = "^[a-zA-Z]{3,4}$",
      maxLength = 4,
      example = "PPRS"
  )
  String system;
}
