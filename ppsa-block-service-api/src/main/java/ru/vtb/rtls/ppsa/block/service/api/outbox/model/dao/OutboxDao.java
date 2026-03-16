package ru.vtb.rtls.ppsa.block.service.api.outbox.model.dao;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import ru.vtb.rtls.ppsa.block.service.api.outbox.model.enums.OutboxStatus;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;

@SuppressFBWarnings("THROWS_METHOD_THROWS_RUNTIMEEXCEPTION")
@RequiredArgsConstructor
public class OutboxDao {

  private static final ZoneId ZONE_ID_UTC = ZoneId.of("UTC");

  private final NamedParameterJdbcTemplate jdbcTemplate;
  private final Clock clock;

  private static final String INSERT_MESSAGE = """
      INSERT INTO ppsa_outbox.pubsub_outbox
        (id, create_time, client, direction, topic, msg_key, msg_payload, retry_count, outbox_status, headers)
        VALUES (:id, :createTime, :client, :direction, :topic, :msgKey, :msgPayload, :retryCount, :outbox_status, :headers)
      """;

  public UUID insert(String client,
                     String direction,
                     String topic,
                     String msgKey,
                     String msgPayload,
                     String headers) {
    UUID id = UUID.randomUUID();
    SqlParameterSource parameters = new MapSqlParameterSource()
        .addValue("id", id)
        .addValue("createTime", toTimestampInUtc(Instant.now(clock)))
        .addValue("client", client)
        .addValue("direction", direction)
        .addValue("topic", topic)
        .addValue("msgKey", msgKey)
        .addValue("msgPayload", msgPayload)
        .addValue("retryCount", 0)
        .addValue("outbox_status", OutboxStatus.CREATED.name())
        .addValue("headers", headers);

    int updatedRows = jdbcTemplate.update(INSERT_MESSAGE, parameters);
    if (updatedRows != 1) {
      throw new RuntimeException("The number of rows updated: " + updatedRows);
    }
    return id;
  }

  private Timestamp toTimestampInUtc(Instant instant) {
    if (instant != null) {
      LocalDateTime dateTime = LocalDateTime.ofInstant(instant, ZONE_ID_UTC);
      return Timestamp.valueOf(dateTime);
    }
    return null;
  }
}
