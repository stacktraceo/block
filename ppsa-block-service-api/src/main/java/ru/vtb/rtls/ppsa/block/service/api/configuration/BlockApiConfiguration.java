package ru.vtb.rtls.ppsa.block.service.api.configuration;

import org.jooq.DSLContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import ru.vtb.rtls.ppsa.api.generator.base.DictionaryExtractor;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;
import ru.vtb.rtls.ppsa.block.service.api.utils.GlobalInstantSerializer;
import ru.vtb.rtls.ppsa.dbmodel.collector.CommonEntityCollectorFactory;
import ru.vtb.rtls.ppsa.dbmodel.config.JooqMasterProperties;
import ru.vtb.rtls.ppsa.dbmodel.repository.EventRepository;
import ru.vtb.rtls.ppsa.dbmodel.repository.OperationsRepository;
import ru.vtb.rtls.ppsa.dbmodel.repository.ProductInstanceBlocksRepository;
import ru.vtb.rtls.ppsa.dbmodel.repository.ProductInstanceRepository;
import ru.vtb.rtls.ppsa.dbmodel.repository.RegisterValuesRepository;
import ru.vtb.rtls.ppsa.dbmodel.repository.RegistersRepository;
import ru.vtb.rtls.ppsa.dictionary.model.configuration.JooqDictionaryProperties;
import ru.vtb.rtls.ppsa.dictionary.model.repository.dict.Dict097Tbl1Repository;

import java.time.Clock;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;

@Configuration
@ConfigurationPropertiesScan
@EnableConfigurationProperties({JooqMasterProperties.class, JooqDictionaryProperties.class})
public class BlockApiConfiguration {

  @Value("${spring.application.timezone}")
  private String timezone;

  @Bean
  public Clock clock() {
    return Clock.system(ZoneId.of(timezone));
  }

  @Bean
  @Primary
  public TimeService timeService(Clock clock) {
    return new TimeService(clock);
  }

  @Bean
  public Jackson2ObjectMapperBuilderCustomizer instantCustomizer() {
    DateTimeFormatter instantIsoMillisDateTimeFormatter = new DateTimeFormatterBuilder()
        .appendPattern("yyyy-MM-dd'T'HH:mm:ss.SSS")
        .appendOffsetId()
        .toFormatter()
        .withZone(ZoneId.of(timezone));

    return builder -> builder.serializers(new GlobalInstantSerializer(instantIsoMillisDateTimeFormatter));
  }

  @Bean
  public CommonEntityCollectorFactory commonEntityCollectorFactory(
      ProductInstanceRepository productInstanceRepository,
      RegistersRepository registersRepository,
      RegisterValuesRepository registerValuesRepository,
      EventRepository eventRepository,
      OperationsRepository operationsRepository,
      ProductInstanceBlocksRepository productInstanceBlocksRepository,
      DictionaryExtractor dictionaryExtractor
  ) {
    return new CommonEntityCollectorFactory(
        productInstanceRepository,
        registersRepository,
        registerValuesRepository,
        eventRepository,
        operationsRepository,
        productInstanceBlocksRepository,
        dictionaryExtractor
    );
  }

  //TODO Перевести на сервис справочников с кешированием
  @Bean
  public Dict097Tbl1Repository dict097Tbl1Repository(JooqDictionaryProperties properties, DSLContext dsl) {
    return new Dict097Tbl1Repository(properties, dsl);
  }
}
