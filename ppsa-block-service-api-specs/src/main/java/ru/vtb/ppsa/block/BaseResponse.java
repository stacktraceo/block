package ru.vtb.ppsa.block;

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
public class BaseResponse<T> {
  private T data;
  private Status status;

  @Setter
  @Getter
  private static ApplicationNameProvider applicationNameProvider;

  public static <T> BaseResponse<T> success(T data, String cid) {
    return new BaseResponse<>(data, Status.builder()
        .generator("ppsa-block")
        .cid(cid)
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
