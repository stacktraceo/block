package ru.vtb.rtls.ppsa.block.service.api.configuration;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.annotation.EnableRetry;

@Slf4j
@Configuration
@EnableRetry
@ConditionalOnProperty(value = "app.retryable.enabled", havingValue = "true")
public class RetryConfiguration {

  @PostConstruct
  public void init() {
    log.info("Initializing retry configuration");
  }
}
