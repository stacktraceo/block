package ru.vtb.rtls.ppsa.block.service.api.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import ru.vtb.rtls.ppsa.block.service.api.outbox.handler.OutboxMessageHandler;
import ru.vtb.rtls.ppsa.block.service.api.outbox.model.dao.OutboxDao;

import java.time.Clock;

@Configuration
public class OutboxConfiguration {

  @Bean
  public OutboxDao outboxDao(NamedParameterJdbcTemplate jdbcTemplate, Clock clock) {
    return new OutboxDao(jdbcTemplate, clock);
  }

  @Bean
  public OutboxMessageHandler outboxMessageHandler(OutboxDao outboxDao) {
    return new OutboxMessageHandler(outboxDao);
  }

}
