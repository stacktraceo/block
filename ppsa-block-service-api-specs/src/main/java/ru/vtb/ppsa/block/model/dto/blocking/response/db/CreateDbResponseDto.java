package ru.vtb.ppsa.block.model.dto.blocking.response.db;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import ru.vtb.ppsa.block.model.dto.base.IdentifierUuidDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.ProductInstanceAccountDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.ProductInstanceBlockResponseDto;

import java.time.OffsetDateTime;

@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CreateDbResponseDto extends IdentifierUuidDto {
  private OffsetDateTime executeDate;
  private ProductInstanceBlockResponseDto productInstanceBlock;
  private ProductInstanceAccountDto productInstanceAccount;
}
