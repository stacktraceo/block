package ru.vtb.ppsa.block.model.dto.livingwage.create;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import ru.vtb.ppsa.block.model.dto.livingwage.BaseRequestDataDto;

@Data
@EqualsAndHashCode(callSuper = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CreateRequestDataDto extends BaseRequestDataDto {

  @JsonProperty("productInstanceBlock")
  @Schema(description = "Данные о владельце продукта")
  @Valid
  @NotNull
  private ProductInstanceBlockDto productInstanceBlock;

}
