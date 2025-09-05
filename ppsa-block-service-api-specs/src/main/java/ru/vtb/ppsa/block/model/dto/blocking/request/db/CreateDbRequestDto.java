package ru.vtb.ppsa.block.model.dto.blocking.request.db;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.NoArgsConstructor;
import ru.vtb.ppsa.block.model.dto.blocking.request.CommonRequestDto;

@Schema(name = "CreateDbRequestDto")
@NoArgsConstructor
public class CreateDbRequestDto extends CommonRequestDto<CreateDbRequestDataDto> {

  public CreateDbRequestDto(CreateDbRequestDataDto data) {
    super(data);
  }
}
