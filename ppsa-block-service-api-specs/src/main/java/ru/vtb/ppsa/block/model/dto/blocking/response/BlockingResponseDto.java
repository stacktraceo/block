package ru.vtb.ppsa.block.model.dto.blocking.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

@Builder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BlockingResponseDto {
  @JsonProperty("id")
  @Schema(
      type = "string",
      requiredMode = Schema.RequiredMode.REQUIRED,
      maxLength = 36,
      pattern = "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$"
  )
  @NotNull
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

  @JsonProperty("executeDate")
  @NotNull
  OffsetDateTime executeDate;

  @JsonProperty("productInstanceAccount")
  @NotNull
  @Valid ProductInstanceAccountDto productInstanceAccountDto;

  @JsonProperty("productInstanceBlock")
  @NotNull
  @Valid
  ProductInstanceBlockResponseDto productInstanceBlock;
}
