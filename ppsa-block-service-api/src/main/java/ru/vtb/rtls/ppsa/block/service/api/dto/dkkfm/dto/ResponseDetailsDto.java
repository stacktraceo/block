package ru.vtb.rtls.ppsa.block.service.api.dto.dkkfm.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
public class ResponseDetailsDto {

  private UUID responseId;

  private Instant responseDate;

  private String requestId;

  private String clientId;
}
