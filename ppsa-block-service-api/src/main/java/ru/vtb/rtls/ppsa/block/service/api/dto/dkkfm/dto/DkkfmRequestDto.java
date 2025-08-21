package ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DkkfmRequestDto {

  @NotNull
  private RequestDetailsDto request;

  @NotEmpty
  private List<ProductDto> products;

  @Valid
  private List<AccountDto> accounts;

  @Valid
  private List<CardDto> cards;
}
