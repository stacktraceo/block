package ru.vtb.ppsa.block.model.dto.blocking.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
public class ErrorResp {

  @Min(0) @Max(2147483647)
  @Schema(name = "code", description = "Код ошибки", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
  @JsonProperty("code")
  private Integer code;

  @Size(max = 255)
  @Schema(name = "message", description = "Сообщение об ошибке", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
  @JsonProperty("message")
  private String message;
}
