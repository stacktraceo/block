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
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import ru.vtb.ppsa.block.model.dto.BaseResponseDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.arrest.ArrestRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.cancel.CancelRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.change.ChangeReqDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.db.CreateDbRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.suspension.BankruptDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.suspension.CourtDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.suspension.SuspensionDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.techarrest.TechArrestRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.BlockingResponseDto;
import ru.vtb.ppsa.block.model.dto.blocking.response.ErrorResp;
import ru.vtb.ppsa.block.model.dto.blocking.response.db.CreateDbResponseDto;
import ru.vtb.ppsa.block.util.RequestConstants;

@RequestMapping("/blocking")
public interface BlockingResource {

  @Operation(operationId = "createArrest", description = "Установка ареста")
  @Tag(
      name = "API для установки ареста",
      description = "Установка ареста"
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
  @PostMapping(value = "/createArrest", produces = MediaType.APPLICATION_JSON_VALUE, consumes = MediaType.APPLICATION_JSON_VALUE)
  @Parameters({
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
      )
  })
  BaseResponseDto<BlockingResponseDto> createArrest(
      @RequestBody @Valid ArrestRequestDto arrestRequestDataDto,
      @RequestHeader(RequestConstants.Header.X_MDM_ID) String mdmId,
      @RequestHeader(RequestConstants.Header.X_CALL_ID) String callId);

  @Operation(operationId = "createTechArrest", description = "Установка тех ареста")
  @Tag(
      name = "API для установки тех ареста",
      description = "Установка тех ареста"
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
  @PostMapping(value = "/createTechArrest", produces = MediaType.APPLICATION_JSON_VALUE, consumes = MediaType.APPLICATION_JSON_VALUE)
  @Parameters({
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
      )
  })
  BaseResponseDto<BlockingResponseDto> createTechArrest(
      @RequestBody @Valid TechArrestRequestDto arrestRequestDto,
      @RequestHeader(RequestConstants.Header.X_MDM_ID) String mdmId,
      @RequestHeader(RequestConstants.Header.X_CALL_ID) String callId);

  @Operation(operationId = "createSuspension", description = "Установка приостановления")
  @Tag(
      name = "API для установки приостановления",
      description = "Установка приостановления"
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
  @PostMapping(value = "/suspension", produces = MediaType.APPLICATION_JSON_VALUE, consumes = MediaType.APPLICATION_JSON_VALUE)
  @Parameters({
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
      )
  })
  BaseResponseDto<BlockingResponseDto> createSuspension(
      @RequestBody @Valid SuspensionDto suspensionCourtBankruptDto,
      @RequestHeader(RequestConstants.Header.X_MDM_ID) String mdmId,
      @RequestHeader(RequestConstants.Header.X_CALL_ID) String callId);

  @Operation(operationId = "createCourt", description = "Установка ареста по суду")
  @Tag(
      name = "API для установки ареста по суду",
      description = "Установка ареста по суду"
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
  @PostMapping(value = "/court", produces = MediaType.APPLICATION_JSON_VALUE, consumes = MediaType.APPLICATION_JSON_VALUE)
  @Parameters({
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
      )
  })
  BaseResponseDto<BlockingResponseDto> createCourt(
      @RequestBody @Valid CourtDto suspensionCourtBankruptDto,
      @RequestHeader(RequestConstants.Header.X_MDM_ID) String mdmId,
      @RequestHeader(RequestConstants.Header.X_CALL_ID) String callId);

  @Operation(operationId = "createBankrupt", description = "Установка блокировки по банкротству")
  @Tag(
      name = "API для установки блокировки по банкротству",
      description = "Установка блокировки по банкротству"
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
  @PostMapping(value = "/bankrupt", produces = MediaType.APPLICATION_JSON_VALUE, consumes = MediaType.APPLICATION_JSON_VALUE)
  @Parameters({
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
      )
  })
  BaseResponseDto<BlockingResponseDto> createBankrupt(
      @RequestBody @Valid BankruptDto suspensionCourtBankruptDto,
      @RequestHeader(RequestConstants.Header.X_MDM_ID) String mdmId,
      @RequestHeader(RequestConstants.Header.X_CALL_ID) String callId);

  @Operation(operationId = "change", description = "Корректировка ареста/техареста")
  @Tag(
      name = "API для корректировки ареста/техареста",
      description = "Корректировка ареста/техареста"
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
  @PostMapping(value = "/change", produces = MediaType.APPLICATION_JSON_VALUE, consumes = MediaType.APPLICATION_JSON_VALUE)
  @Parameters({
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
      )
  })
  BaseResponseDto<BlockingResponseDto> change(
      @RequestBody @Valid ChangeReqDto changeReqDto,
      @RequestHeader(RequestConstants.Header.X_MDM_ID) String mdmId,
      @RequestHeader(RequestConstants.Header.X_CALL_ID) String callId);

  @Operation(operationId = "cancel", description = "Отмена ареста/техареста/приостановления")
  @Tag(
      name = "API для отмены ареста/техареста/приостановления",
      description = "Отмена ареста/техареста/приостановления"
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
      )
  })
  BaseResponseDto<BlockingResponseDto> cancel(
      @RequestBody @Valid CancelRequestDto changeRequestDto,
      @RequestHeader(RequestConstants.Header.X_MDM_ID) String mdmId,
      @RequestHeader(RequestConstants.Header.X_CALL_ID) String callId);

  @Operation(operationId = "createDB", description = "Установка блокировки ДБ")
  @Tag(
      name = "API для блокировки ДБ",
      description = "Блокировка Департамента Безопасности"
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
  @PostMapping(value = "/create-db", produces = MediaType.APPLICATION_JSON_VALUE, consumes = MediaType.APPLICATION_JSON_VALUE)
  @Parameters({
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
      )
  })
  BaseResponseDto<CreateDbResponseDto> createDb(@RequestBody @Valid CreateDbRequestDto requestDto,
                                                @RequestHeader(RequestConstants.Header.X_MDM_ID) String mdmId,
                                                @RequestHeader(RequestConstants.Header.X_CALL_ID) String callId);
}
