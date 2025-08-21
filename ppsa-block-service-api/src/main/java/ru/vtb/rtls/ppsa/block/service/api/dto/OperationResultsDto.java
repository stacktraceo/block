package ru.vtb.rtls.ppsa.block.service.api.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public final class OperationResultsDto {
  private ProductInstancePrpDto productInstance;
 // private List<Etag> etagList;

  public OperationResultsDto(ProductInstancePrpDto productInstance) {
    this.productInstance = productInstance;
  }
}
