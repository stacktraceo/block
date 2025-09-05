package ru.vtb.ppsa.block.model.dto.blocking.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Builder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProductInstanceBlockResponseDto {
  @JsonProperty("id")
  @NotNull
  @Size(max = 30)
  String id;

  @JsonProperty("system")
  @NotNull
  @Size(max = 10)
  String system;

  @JsonProperty("restrictedAmount")
  AmountResponseDto restrictedAmount;
}
