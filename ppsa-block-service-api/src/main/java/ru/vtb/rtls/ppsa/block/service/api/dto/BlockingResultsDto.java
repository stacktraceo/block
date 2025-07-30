package ru.vtb.rtls.ppsa.block.service.api.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceEntity;

import java.util.UUID;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
public final class BlockingResultsDto<DataT> {
  private ProductInstanceEntity productInstance;
  private DataT responseData;
  private UUID productInstanceConditionId;

  public BlockingResultsDto(ProductInstanceEntity productInstance, DataT responseData) {
    this.productInstance = productInstance;
    this.responseData = responseData;
  }
}
