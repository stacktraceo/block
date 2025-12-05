package ru.vtb.ppsa.block.resource;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import ru.vtb.ppsa.block.model.dto.BaseResponseDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.ErrorResp;
import ru.vtb.ppsa.block.model.dto.livingwage.BaseResponseDataDto;
import ru.vtb.ppsa.block.model.dto.livingwage.cancel.CancelRequestDto;
import ru.vtb.ppsa.block.model.dto.livingwage.create.CreateRequestDto;
import ru.vtb.ppsa.block.model.dto.livingwage.recalculation.ConditionRecalculationDto;
import ru.vtb.ppsa.block.util.RequestConstants;

@RequestMapping("/living-wage")
public interface LivingWageResource {

  @Operation(operationId = "createLW", description = "Установка прожиточного минимума")
  @Tag(
      name = "API для установки прожиточного минимума",
      description = "Установка прожиточного минимума"
  )
  @ApiResponses({
      @ApiResponse(
          responseCode = "200",
          description = "OK"
      ),
      @ApiResponse(
          responseCode = "400",
          description = "Ошибка обработки параметров запроса",
          content = {
              @Content(
                  mediaType = MediaType.APPLICATION_JSON_VALUE,
                  schema = @Schema(implementation = ErrorResp.class)
              )
          }
      )
  })
  @PostMapping(value = "/create", produces = MediaType.APPLICATION_JSON_VALUE, consumes = MediaType.APPLICATION_JSON_VALUE)
  @Parameters({
      @Parameter(
          in = ParameterIn.HEADER,
          name = RequestConstants.Header.X_INITIATOR_SERVICE,
          description = "Идентификатор вызывающей системы",
          required = true,
          schema = @Schema(type = "string", minLength = 1, maxLength = 255)
      ),
      @Parameter(
          in = ParameterIn.HEADER,
          name = RequestConstants.Header.X_INITIATOR_HOST,
          description = "Хост вызывающей системы",
          required = true,
          schema = @Schema(type = "string", minLength = 1, maxLength = 255)
      ),
      @Parameter(
          in = ParameterIn.HEADER,
          name = RequestConstants.Header.X_CALL_ID,
          description = "Уникальный ID запроса",
          required = true,
          schema = @Schema(type = "string", minLength = 1, maxLength = 255)
      ),
      @Parameter(
          in = ParameterIn.HEADER,
          name = RequestConstants.Header.X_MDM_ID,
          description = "Идентификатор клиента",
          required = true,
          schema = @Schema(type = "string", minLength = 1, maxLength = 255)
      ),
      @Parameter(
          in = ParameterIn.HEADER,
          name = RequestConstants.Header.X_MESSAGE_ID,
          description = "Уникальный ID сообщения",
          required = true,
          schema = @Schema(
              type = "string",
              pattern = "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$",
              minLength = 1, maxLength = 36)
      )
  })
  BaseResponseDto<BaseResponseDataDto> createLw(
      @RequestHeader(RequestConstants.Header.X_MDM_ID) @NotBlank @Size(max = 255) String mdmId,
      @RequestHeader(RequestConstants.Header.X_CALL_ID) @NotBlank @Size(max = 255) String callId,
      @RequestHeader(RequestConstants.Header.X_MESSAGE_ID) @NotBlank @Size(max = 36) String messageId,
      @RequestHeader(RequestConstants.Header.X_INITIATOR_SERVICE) @NotBlank @Size(max = 255) String initiatorService,
      @RequestHeader(RequestConstants.Header.X_INITIATOR_HOST) @NotBlank @Size(max = 255) String initiatorHost,
      @RequestBody @Valid CreateRequestDto createRequestDto);

  @Operation(operationId = "cancelLW", description = "Отмена прожиточного минимума")
  @Tag(
      name = "API для отмены прожиточного минимума",
      description = "Отмена прожиточного минимума"
  )
  @ApiResponses({
      @ApiResponse(
          responseCode = "200",
          description = "OK"
      ),
      @ApiResponse(
          responseCode = "400",
          description = "Ошибка обработки параметров запроса",
          content = {
              @Content(
                  mediaType = MediaType.APPLICATION_JSON_VALUE,
                  schema = @Schema(implementation = ErrorResp.class)
              )
          }
      )
  })
  @PostMapping(value = "/cancel", produces = MediaType.APPLICATION_JSON_VALUE, consumes = MediaType.APPLICATION_JSON_VALUE)
  @Parameters({
      @Parameter(
          in = ParameterIn.HEADER,
          name = RequestConstants.Header.X_INITIATOR_SERVICE,
          description = "Идентификатор вызывающей системы",
          required = true,
          schema = @Schema(type = "string", minLength = 1, maxLength = 255)
      ),
      @Parameter(
          in = ParameterIn.HEADER,
          name = RequestConstants.Header.X_INITIATOR_HOST,
          description = "Хост вызывающей системы",
          required = true,
          schema = @Schema(type = "string", minLength = 1, maxLength = 255)
      ),
      @Parameter(
          in = ParameterIn.HEADER,
          name = RequestConstants.Header.X_CALL_ID,
          description = "Уникальный ID запроса",
          required = true,
          schema = @Schema(type = "string", minLength = 1, maxLength = 255)
      ),
      @Parameter(
          in = ParameterIn.HEADER,
          name = RequestConstants.Header.X_MDM_ID,
          description = "Идентификатор клиента",
          required = true,
          schema = @Schema(type = "string", minLength = 1, maxLength = 255)
      ),
      @Parameter(
          in = ParameterIn.HEADER,
          name = RequestConstants.Header.X_MESSAGE_ID,
          description = "Уникальный ID сообщения",
          required = true,
          schema = @Schema(
              type = "string",
              pattern = "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$",
              minLength = 1, maxLength = 36)
      )
  })
  BaseResponseDto<BaseResponseDataDto> cancelLw(
      @RequestHeader(RequestConstants.Header.X_MDM_ID) @NotBlank @Size(max = 255) String mdmId,
      @RequestHeader(RequestConstants.Header.X_CALL_ID) @NotBlank @Size(max = 255) String callId,
      @RequestHeader(RequestConstants.Header.X_MESSAGE_ID) @NotBlank @Size(max = 36) String messageId,
      @RequestHeader(RequestConstants.Header.X_INITIATOR_SERVICE) @NotBlank @Size(max = 255) String initiatorService,
      @RequestHeader(RequestConstants.Header.X_INITIATOR_HOST) @NotBlank @Size(max = 255) String initiatorHost,
      @RequestBody @Valid CancelRequestDto cancelRequestDto);

  @Operation(operationId = "recalculations", description = "Пересчет прожиточного минимума")
  @Tag(
      name = "API для пересчета прожиточного минимума",
      description = "Пересчет прожиточного минимума"
  )
  @ApiResponses({
      @ApiResponse(
          responseCode = "200",
          description = "OK"
      ),
      @ApiResponse(
          responseCode = "400",
          description = "Ошибка обработки параметров запроса",
          content = {
              @Content(
                  mediaType = MediaType.APPLICATION_JSON_VALUE,
                  schema = @Schema(implementation = ErrorResp.class)
              )
          }
      )
  })
  @PostMapping(value = "/recalculations", produces = MediaType.APPLICATION_JSON_VALUE, consumes = MediaType.APPLICATION_JSON_VALUE)
  @Parameters({
      @Parameter(
          in = ParameterIn.HEADER,
          name = RequestConstants.Header.X_INITIATOR_SERVICE,
          description = "Идентификатор вызывающей системы",
          required = true,
          schema = @Schema(type = "string", minLength = 1, maxLength = 255)
      ),
      @Parameter(
          in = ParameterIn.HEADER,
          name = RequestConstants.Header.X_CALL_ID,
          description = "Уникальный ID запроса",
          required = true,
          schema = @Schema(type = "string", minLength = 1, maxLength = 255)
      )
  })
  BaseResponseDto<BaseResponseDataDto> recalculations(
      @RequestHeader(RequestConstants.Header.X_CALL_ID) @NotBlank @Size(max = 255) String callId,
      @RequestHeader(RequestConstants.Header.X_INITIATOR_SERVICE) @NotBlank @Size(max = 255) String initiatorService,
      @RequestBody @Valid ConditionRecalculationDto conditionRecalculationDto);

  @Operation(operationId = "recalculations", description = "Пересчет прожиточного минимума")
  @Tag(
      name = "API для пересчета прожиточного минимума",
      description = "Пересчет прожиточного минимума"
  )
  @ApiResponses({
      @ApiResponse(
          responseCode = "200",
          description = "OK"
      ),
      @ApiResponse(
          responseCode = "400",
          description = "Ошибка обработки параметров запроса",
          content = {
              @Content(
                  mediaType = MediaType.APPLICATION_JSON_VALUE,
                  schema = @Schema(implementation = ErrorResp.class)
              )
          }
      )
  })
  @PostMapping(value = "/month-recalculation", produces = MediaType.APPLICATION_JSON_VALUE, consumes = MediaType.APPLICATION_JSON_VALUE)
  @Parameters({
      @Parameter(
          in = ParameterIn.HEADER,
          name = RequestConstants.Header.X_INITIATOR_SERVICE,
          description = "Идентификатор вызывающей системы",
          required = true,
          schema = @Schema(type = "string", minLength = 1, maxLength = 255)
      ),
      @Parameter(
          in = ParameterIn.HEADER,
          name = RequestConstants.Header.X_CALL_ID,
          description = "Уникальный ID запроса",
          required = true,
          schema = @Schema(type = "string", minLength = 1, maxLength = 255)
      )
  })
  BaseResponseDto<BaseResponseDataDto> monthRecalculation(
      @RequestHeader(RequestConstants.Header.X_CALL_ID) @NotBlank @Size(max = 255) String callId,
      @RequestHeader(RequestConstants.Header.X_INITIATOR_SERVICE) @NotBlank @Size(max = 255) String initiatorService,
      @RequestBody @Valid ConditionRecalculationDto conditionRecalculationDto);

}
