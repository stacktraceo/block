package ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto;

import lombok.Data;

import java.util.List;

@Data
public class DkkfmResponseDataDto {
  private DkkfmResponseDto dkkfmResponseDto;
  private List<EventStreamingDto> eventStreamingDtoList;
}
