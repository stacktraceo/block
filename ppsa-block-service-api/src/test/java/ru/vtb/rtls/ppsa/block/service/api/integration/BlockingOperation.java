package ru.vtb.rtls.ppsa.block.service.api.integration;

import ru.vtb.ppsa.block.BaseResponse;
import ru.vtb.ppsa.block.model.dto.blocking.request.CommonRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.BlockingResponseDto;

@FunctionalInterface
public interface BlockingOperation<T extends CommonRequestDto<?>> {
  BaseResponse<BlockingResponseDto> execute(T requestDto, String param1, String param2);
}
