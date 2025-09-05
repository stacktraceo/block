package ru.vtb.ppsa.block.model.dto.blocking.request.suspension;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import ru.vtb.ppsa.block.model.dto.blocking.request.common.CommonProductInstanceBlockDto;

@Data
@EqualsAndHashCode(callSuper = true)
public class SuspensionCourtBankruptProdInstBlockDto extends CommonProductInstanceBlockDto {
  @JsonProperty("type")
  @Size(max = 25)
  @NotBlank
  private String type;
}
