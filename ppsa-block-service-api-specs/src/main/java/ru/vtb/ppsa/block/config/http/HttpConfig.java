package ru.vtb.ppsa.block.config.http;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.vtb.ppsa.block.model.dto.BaseResponseDto;

@Configuration
public class HttpConfig {
  @Bean
  public ApplicationNameProvider applicationNameProvider() {
    ApplicationNameProvider provider = new ApplicationNameProvider();
    BaseResponseDto.setApplicationNameProvider(provider);
    return provider;
  }
}
