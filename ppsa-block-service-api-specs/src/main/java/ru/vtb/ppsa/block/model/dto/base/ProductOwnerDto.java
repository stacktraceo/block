package ru.vtb.ppsa.block.model.dto.base;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Schema(
    description = "Ссылка на владельца.",
    example = """
          {
              "id": "00000000-0000-0000-0000-000000000001",
              "system": "MDMP"
          }"""
)
public class ProductOwnerDto extends IdentifierDto {

}
