package ru.vtb.rtls.ppsa.block.service.api.integration;

import ru.vtb.ppsa.block.model.dto.BaseResponseDto;
import ru.vtb.ppsa.block.model.dto.BaseRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.BlockingResponseDto;

@FunctionalInterface
public interface BlockingOperation<T extends BaseRequestDto<?>> {
  BaseResponseDto<BlockingResponseDto> execute(T requestDto, String param1, String param2);
}
