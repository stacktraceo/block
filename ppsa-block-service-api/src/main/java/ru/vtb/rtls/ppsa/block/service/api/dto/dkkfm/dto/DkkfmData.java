package ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto;

import lombok.Data;

@Data
public class DkkfmData {
  private PrpStreamingDto prpStreamingDtoList;
  private ProductDto productDto;
}
