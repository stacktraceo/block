package ru.vtb.ppsa.block.model.dto.blocking.request.techarrest;

import io.swagger.v3.oas.annotations.media.Schema;
import ru.vtb.ppsa.block.model.dto.blocking.request.CommonRequestDto;

@Schema(name = "TechArrestRequestDto")
public class TechArrestRequestDto extends CommonRequestDto<TechArrestRequestDataDto> {
}
