package ru.vtb.ppsa.block.model.dto.blocking.request.change;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import ru.vtb.ppsa.block.model.dto.blocking.request.common.AmountDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.common.CommonProductInstanceBlockDto;

@Data
@EqualsAndHashCode(callSuper = true)
public class ChangeReqProductInstanceBlockDto extends CommonProductInstanceBlockDto {
  @JsonProperty("direction")
  @Size(max = 25)
  private String direction;

  @JsonProperty("amount")
  @NotNull
  @Valid
  private AmountDto amount;
}
