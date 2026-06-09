package ru.vtb.ppsa.block.model.dto.blocking.request.cancel;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import ru.vtb.ppsa.block.model.dto.blocking.request.common.CommonBlockingRequestDataDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.common.CommonProductInstanceBlockDto;

@Data
@EqualsAndHashCode(callSuper = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(name = "CancelRequestDataDto")
public class CancelRequestDataDto extends CommonBlockingRequestDataDto {

  @JsonProperty("productInstanceBlock")
  @NotNull
  @Valid
  private CommonProductInstanceBlockDto productInstanceBlock;
}
