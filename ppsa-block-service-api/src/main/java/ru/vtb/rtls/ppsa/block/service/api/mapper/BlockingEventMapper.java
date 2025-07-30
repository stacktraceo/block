package ru.vtb.rtls.ppsa.block.service.api.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceBlocksEntity;

@Mapper
public interface BlockingEventMapper {

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "entityVersion", ignore = true)
  @Mapping(target = "dictCurrencyValue", ignore = true)
  ProductInstanceBlocksEntity mapProdInstBlock(ProductInstanceBlocksEntity source);

}
