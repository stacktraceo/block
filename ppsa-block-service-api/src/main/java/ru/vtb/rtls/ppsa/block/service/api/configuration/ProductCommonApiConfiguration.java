package ru.vtb.rtls.ppsa.block.service.api.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
@ConfigurationPropertiesScan
public class ProductCommonApiConfiguration {

  @Value("${spring.application.timezone}")
  private String timezone;

  @Bean
  public Clock clock() {
    return Clock.system(ZoneId.of(timezone));
  }

  @Bean
  @Primary
  TimeService timeService(Clock clock) {
    return new TimeService(clock);
  }

}
