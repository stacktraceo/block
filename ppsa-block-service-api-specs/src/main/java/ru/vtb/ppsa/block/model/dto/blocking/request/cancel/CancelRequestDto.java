package ru.vtb.ppsa.block.model.dto.blocking.request.cancel;

import io.swagger.v3.oas.annotations.media.Schema;
import ru.vtb.ppsa.block.model.dto.blocking.request.CommonRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.common.CommonBlockingRequestDataDto;

@Schema(name = "CancelRequestDto")
public class CancelRequestDto extends CommonRequestDto<CommonBlockingRequestDataDto> {
}
