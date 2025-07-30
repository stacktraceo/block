package ru.vtb.ppsa.block.config.http;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ApplicationNameProvider {

  @Value("${spring.application.name}")
  private String applicationName;

}
