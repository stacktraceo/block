package ru.vtb.ppsa.block.model.dto.blocking.request.db;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.vtb.ppsa.block.model.dto.blocking.request.common.CommonProductInstanceBlockDto;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProductInstanceDbBlockRequestDto extends CommonProductInstanceBlockDto {
  @Size(max = 255)
  @Schema(example = "DB_FULL", requiredMode = Schema.RequiredMode.REQUIRED)
  @NotEmpty
  private String type;
}
