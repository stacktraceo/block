package ru.vtb.ppsa.block.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import lombok.Generated;

@Schema(
    name = "CommonRequestDto",
    description = "Тело запроса с типовым набором атрибутов"
)
public class BaseRequestDto<DataT> {

  @Schema(
      description = "Тело запроса.",
      requiredMode = Schema.RequiredMode.REQUIRED
  )
  private @Valid DataT data;

  @Generated
  public DataT getData() {
    return this.data;
  }

  @Generated
  public BaseRequestDto<DataT> setData(DataT data) {
    this.data = data;
    return this;
  }

  @Generated
  public boolean equals(Object o) {
    if (o == this) {
      return true;
    } else if (!(o instanceof BaseRequestDto)) {
      return false;
    } else {
      BaseRequestDto<?> other = (BaseRequestDto) o;
      if (!other.canEqual(this)) {
        return false;
      } else {
        Object thisData = this.getData();
        Object otherData = other.getData();
        if (thisData == null) {
          if (otherData != null) {
            return false;
          }
        } else if (!thisData.equals(otherData)) {
          return false;
        }

        return true;
      }
    }
  }

  @Generated
  protected boolean canEqual(Object other) {
    return other instanceof BaseRequestDto;
  }

  @Generated
  public int hashCode() {
    int result = 1;
    Object data = this.getData();
    result = result * 59 + (data == null ? 43 : data.hashCode());
    return result;
  }

  @Generated
  public String toString() {
    return "CommonRequestDto(data=" + this.getData() + ")";
  }

  @Generated
  public BaseRequestDto(DataT data) {
    this.data = data;
  }

  @Generated
  public BaseRequestDto() {
  }
}
