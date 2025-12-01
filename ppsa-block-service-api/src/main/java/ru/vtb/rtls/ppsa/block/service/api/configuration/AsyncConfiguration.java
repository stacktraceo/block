package ru.vtb.rtls.ppsa.block.service.api.configuration;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

@Slf4j
@EnableAsync
@Configuration
public class AsyncConfiguration {

  @PostConstruct
  public void init() {
    log.info("Initializing async configuration");
  }
}
