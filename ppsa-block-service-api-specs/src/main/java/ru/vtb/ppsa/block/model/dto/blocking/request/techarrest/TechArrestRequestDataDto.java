package ru.vtb.ppsa.block.model.dto.blocking.request.techarrest;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import ru.vtb.ppsa.block.model.dto.blocking.request.common.CommonBlockingRequestDataDto;

@Data
@EqualsAndHashCode(callSuper = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TechArrestRequestDataDto extends CommonBlockingRequestDataDto {

  @JsonProperty("productInstanceBlock")
  @NotNull
  @Valid
  private TechArrestProductInstanceBlockDto productInstanceBlock;
}
