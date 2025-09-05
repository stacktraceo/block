package ru.vtb.ppsa.block.model.dto.blocking.request.arrest;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import ru.vtb.ppsa.block.model.dto.blocking.request.common.CommonArrestDto;

@Data
@EqualsAndHashCode(callSuper = true)
public class ArrestProductInstanceBlockDto extends CommonArrestDto {
  @JsonProperty("class")
  @Size(max = 25)
  @NotBlank
  private String classDto;
}
