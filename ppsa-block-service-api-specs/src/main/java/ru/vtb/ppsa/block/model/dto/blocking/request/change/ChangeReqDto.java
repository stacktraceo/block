package ru.vtb.ppsa.block.model.dto.blocking.request.change;

import io.swagger.v3.oas.annotations.media.Schema;
import ru.vtb.ppsa.block.model.dto.blocking.request.CommonRequestDto;

@Schema(name = "ChangeRequestDto")
public class ChangeReqDto extends CommonRequestDto<ChangeReqDataDto> {
}
