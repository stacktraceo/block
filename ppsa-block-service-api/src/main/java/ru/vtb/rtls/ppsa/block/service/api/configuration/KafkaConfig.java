package ru.vtb.rtls.ppsa.block.service.api.configuration;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JsonSerializer;
import ru.vtb.rtls.ppsa.ppsalogicmodel.Event;

@Configuration
public class KafkaConfig {

  @Bean
  public JsonSerializer<Event> valueSerializer(ObjectMapper mapper) {
    return new JsonSerializer<>(mapper);
  }

  @Bean
  public ProducerFactory<String, Event> producerFactory(
      KafkaProperties props,
      JsonSerializer<Event> valueSerializer
  ) {
    DefaultKafkaProducerFactory<String, Event> pf =
        new DefaultKafkaProducerFactory<>(props.buildProducerProperties());
    pf.setValueSerializer(valueSerializer);
    return pf;
  }

  @Bean
  public KafkaTemplate<String, Event> kafkaTemplate(ProducerFactory<String, Event> pf) {
    return new KafkaTemplate<>(pf);
  }
}
