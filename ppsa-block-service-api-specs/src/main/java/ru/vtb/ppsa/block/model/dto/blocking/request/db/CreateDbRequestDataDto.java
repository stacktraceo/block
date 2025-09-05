package ru.vtb.ppsa.block.model.dto.blocking.request.db;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.vtb.ppsa.block.model.dto.blocking.request.common.CommonBlockingRequestDataDto;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CreateDbRequestDataDto extends CommonBlockingRequestDataDto {

  @JsonProperty("productInstanceBlock")
  @Valid
  @NotNull
  @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
  private ProductInstanceDbBlockRequestDto productInstanceBlock;
}
