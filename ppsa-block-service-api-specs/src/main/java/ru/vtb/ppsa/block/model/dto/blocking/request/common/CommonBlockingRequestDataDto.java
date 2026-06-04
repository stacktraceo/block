package ru.vtb.ppsa.block.model.dto.blocking.request.common;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import ru.vtb.ppsa.block.model.dto.base.ProductOwnerDto;

@Data
public class CommonBlockingRequestDataDto {
  @JsonProperty("id")
  @Schema(
      type = "string",
      requiredMode = Schema.RequiredMode.REQUIRED,
      maxLength = 36,
      pattern = "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$"
  )
  @NotBlank
  private String id;

  @JsonProperty("system")
  @NotBlank
  @Size(max = 20)
  private String system;

  @JsonProperty("productOwner")
  @NotNull
  @Valid
  private ProductOwnerDto productOwner;

  @JsonProperty("productInstanceBlock")
  private CommonProductInstanceBlockDto productInstanceBlock;
}
