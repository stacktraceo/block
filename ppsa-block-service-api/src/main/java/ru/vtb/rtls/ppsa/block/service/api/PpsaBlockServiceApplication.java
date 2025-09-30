package ru.vtb.rtls.ppsa.block.service.api;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import ru.vtb.rtls.pprs.smartreplication.producer.listener.HealthDbPropertyListener;

@SpringBootApplication
public class PpsaBlockServiceApplication {

  public static void main(String[] args) {
    new SpringApplicationBuilder(PpsaBlockServiceApplication.class)
            .listeners(new HealthDbPropertyListener())
            .run(args);
  }

}
