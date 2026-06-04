package ru.vtb.ppsa.block.model.dto.livingwage;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Builder
@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class IdentifierDto {

  @JsonProperty("id")
  @NotBlank
  @Schema(
      description = "Идентификатор",
      requiredMode = Schema.RequiredMode.REQUIRED,
      maxLength = 36
  )
  String id;

  @JsonProperty("system")
  @NotBlank
  @Schema(
      description = "Идентификационный код мастер системы из РИС",
      requiredMode = Schema.RequiredMode.REQUIRED,
      pattern = "^[a-zA-Z]{3,4}$",
      maxLength = 4
  )
  String system;
}
