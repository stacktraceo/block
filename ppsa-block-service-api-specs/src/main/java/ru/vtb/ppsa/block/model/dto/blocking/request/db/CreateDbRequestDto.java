package ru.vtb.ppsa.block.model.dto.blocking.request.db;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.NoArgsConstructor;
import ru.vtb.ppsa.block.model.dto.BaseRequestDto;

@Schema(name = "CreateDbRequestDto")
@NoArgsConstructor
public class CreateDbRequestDto extends BaseRequestDto<CreateDbRequestDataDto> {

  public CreateDbRequestDto(CreateDbRequestDataDto data) {
    super(data);
  }
}
