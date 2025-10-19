package ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto;

import lombok.Data;

@Data
public class DkkfmData {
  private EventStreamingDto eventStreamingDtoList;
  private ProductDto productDto;
}
