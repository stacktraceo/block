package ru.vtb.ppsa.block.model.dto.blocking.request.arrest;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import ru.vtb.ppsa.block.model.dto.blocking.request.common.CommonBlockingRequestDataDto;

@Data
@EqualsAndHashCode(callSuper = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(name = "ArrestRequestDto")
public class ArrestRequestDataDto extends CommonBlockingRequestDataDto {

  @JsonProperty("productInstanceBlock")
  @NotNull
  @Valid
  private ArrestProductInstanceBlockDto productInstanceBlock;
}
