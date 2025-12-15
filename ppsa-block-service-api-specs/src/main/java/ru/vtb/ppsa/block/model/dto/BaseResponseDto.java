package ru.vtb.ppsa.block.model.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.vtb.ppsa.block.config.http.ApplicationNameProvider;

import java.time.OffsetDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BaseResponseDto<T> {

  public static final String DEFAULT_GENERATOR = "ppsa-block";

  private T data;
  private Status status;

  @Setter
  @Getter
  private static ApplicationNameProvider applicationNameProvider;

  public static <T> BaseResponseDto<T> success(T data, String cid) {
    return new BaseResponseDto<>(data, Status.builder()
        .generator(DEFAULT_GENERATOR)
        .cid(cid)
        .build());
  }

  public static <T> BaseResponseDto<T> successWithCodeAndMessage(T data, String cid, String bcode, String message) {
    return new BaseResponseDto<>(data, Status.builder()
        .generator(DEFAULT_GENERATOR)
        .cid(cid)
        .bcode(bcode)
        .message(message)
        .build());
  }

  @Data
  @AllArgsConstructor
  @NoArgsConstructor
  @Builder
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public static class Status {
    String message;
    String bcode;
    OffsetDateTime timestamp;
    String eid;
    String cid;
    String generator;
    String codeDetails;
  }
}
