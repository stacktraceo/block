package ru.vtb.rtls.ppsa.block.service.api.configuration;

import com.fasterxml.jackson.core.JacksonException;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.ListenerExecutionFailedException;
import org.springframework.util.backoff.BackOff;
import org.springframework.util.backoff.FixedBackOff;
import ru.vtb.rtls.ppsa.block.service.api.configuration.properties.DkkfmProperties;
import ru.vtb.rtls.ppsa.block.service.api.exception.DkkfmDtoValidationException;
import ru.vtb.rtls.ppsa.block.service.api.exception.KafkaJsonParseException;

@Configuration
@ConditionalOnProperty(value = "dkkfm.enabled", havingValue = "true")
@RequiredArgsConstructor
@EnableConfigurationProperties({DkkfmProperties.class})
public class DkkfmKafkaConfiguration {

  private final DkkfmProperties dkkfmProperties;

  @Bean
  public ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory() {
    KafkaProperties kafkaProps = dkkfmProperties.getKafka();
    ConsumerFactory<Object, Object> consumerFactory = new DefaultKafkaConsumerFactory<>(kafkaProps.buildConsumerProperties(null));

    ConcurrentKafkaListenerContainerFactory<String, String> factory = new ConcurrentKafkaListenerContainerFactory<>();
    factory.setConsumerFactory(consumerFactory);
    factory.setCommonErrorHandler(errorHandler());
    factory.getContainerProperties().setAckMode(kafkaProps.getListener().getAckMode());
    return factory;
  }

  private DefaultErrorHandler errorHandler() {
    BackOff backOff = new FixedBackOff(2000, 5);
    DefaultErrorHandler errorHandler = new DefaultErrorHandler(backOff);
    errorHandler.addNotRetryableExceptions(
        JacksonException.class,
        KafkaJsonParseException.class,
        ListenerExecutionFailedException.class,
        NullPointerException.class,
        DkkfmDtoValidationException.class);
    return errorHandler;
  }
}
