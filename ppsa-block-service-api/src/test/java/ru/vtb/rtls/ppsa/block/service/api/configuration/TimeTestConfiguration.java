package ru.vtb.rtls.ppsa.block.service.api.configuration;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

@TestConfiguration
public class TimeTestConfiguration {

  @Bean(name = "test")
  @Primary
  public Clock clock() {
    return Clock.fixed(Instant.parse("2024-05-05T10:00:00.00Z"), ZoneId.of("Europe/Moscow"));
  }
}
