package ru.vtb.ppsa.block.model.dto.blocking.request.arrest;

import io.swagger.v3.oas.annotations.media.Schema;
import ru.vtb.ppsa.block.model.dto.blocking.request.CommonRequestDto;

@Schema(name = "ArrestRequestDto")
public class ArrestRequestDto extends CommonRequestDto<ArrestRequestDataDto> {
}
