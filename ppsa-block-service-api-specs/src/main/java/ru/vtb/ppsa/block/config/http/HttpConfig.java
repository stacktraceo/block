package ru.vtb.ppsa.block.config.http;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.vtb.ppsa.block.BaseResponse;

@Configuration
public class HttpConfig {
  @Bean
  public ApplicationNameProvider applicationNameProvider() {
    ApplicationNameProvider provider = new ApplicationNameProvider();
    BaseResponse.setApplicationNameProvider(provider);
    return provider;
  }
}
