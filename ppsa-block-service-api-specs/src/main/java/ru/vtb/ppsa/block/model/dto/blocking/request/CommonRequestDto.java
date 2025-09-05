package ru.vtb.ppsa.block.model.dto.blocking.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import lombok.Generated;

@Schema(
    name = "CommonRequestDto",
    description = "Тело запроса с типовым набором атрибутов"
)
public class CommonRequestDto<DataT> {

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
  public CommonRequestDto<DataT> setData(DataT data) {
    this.data = data;
    return this;
  }

  @Generated
  public boolean equals(Object o) {
    if (o == this) {
      return true;
    } else if (!(o instanceof CommonRequestDto)) {
      return false;
    } else {
      CommonRequestDto<?> other = (CommonRequestDto) o;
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
    return other instanceof CommonRequestDto;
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
  public CommonRequestDto(DataT data) {
    this.data = data;
  }

  @Generated
  public CommonRequestDto() {
  }
}
