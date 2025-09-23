package ru.vtb.ppsa.block.model.dto.blocking.request.common;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CommonProductInstanceBlockDto {
  @JsonProperty("id")
  @Size(max = 36)
  @NotNull
  private String id;

  @JsonProperty("system")
  @Size(max = 20)
  @NotNull
  private String system;
}
