package ru.vtb.ppsa.block.model.dto.livingwage.cancel;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import lombok.EqualsAndHashCode;
import ru.vtb.ppsa.block.model.dto.livingwage.BaseRequestDataDto;

@Data
@EqualsAndHashCode(callSuper = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CancelRequestDataDto extends BaseRequestDataDto {
}
