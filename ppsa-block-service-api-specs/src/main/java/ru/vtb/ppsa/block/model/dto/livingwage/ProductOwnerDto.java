package ru.vtb.ppsa.block.model.dto.livingwage;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Schema(
    description = "Данные о владельце продукта.",
    example = """
          {
              "id": "00000000-0000-0000-0000-000000000001",
              "system": "CSPC"
          }"""
)
public class ProductOwnerDto extends IdentifierDto {

}
