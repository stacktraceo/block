package ru.vtb.ppsa.block.model.dto.blocking.request.suspension;

import io.swagger.v3.oas.annotations.media.Schema;
import ru.vtb.ppsa.block.model.dto.BaseRequestDto;

@Schema(name = "SuspensionCourtBankruptDto")
public abstract class SuspensionCourtBankruptDto extends BaseRequestDto<SuspensionCourtBankruptDataDto> {
}
