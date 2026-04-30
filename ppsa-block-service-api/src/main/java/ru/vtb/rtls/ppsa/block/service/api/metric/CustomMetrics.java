package ru.vtb.rtls.ppsa.block.service.api.metric;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import ru.vtb.rtls.ppsa.observability.metrics.core.api.CounterProcessor;
import ru.vtb.rtls.ppsa.observability.metrics.core.helpers.CounterPattern;
import ru.vtb.rtls.ppsa.observability.metrics.core.helpers.CounterTagPattern;

import java.util.List;

@Component
public final class CustomMetrics {

  public static final String TOPIC_NAME = "topic";

  public static final CounterPattern EVENT_SEND_SUCCESS = new CounterPattern(
      "ppsa_block_kafka_send_success",
      "Количество сообщений, которые были успешно отправлены в Kafka"
  );
  public static final CounterPattern EVENT_SEND_ERROR = new CounterPattern(
      "ppsa_block_kafka_send_error",
      "Количество сообщений, которые не были доставлены в Kafka"
  );
  public static final CounterPattern LW_MODIFY_SUCCESS = new CounterPattern(
      "ppsa_block_lw_modify_success",
      "Living Wage. Успешный вызов постобработки"
  );
  public static final CounterPattern LW_MODIFY_ERROR = new CounterPattern(
      "ppsa_block_lw_modify_error",
      "Living Wage. Неуспешный вызов постобработки"
  );
  public static final CounterPattern LW_BALANCE_AVAILABLE_SUCCESS = new CounterPattern(
      "ppsa_block_lw_balance_available_success",
      "Living Wage. Успешный вызов расчета ДО"
  );
  public static final CounterPattern LW_BALANCE_AVAILABLE_ERROR = new CounterPattern(
      "ppsa_block_lw_balance_available_error",
      "Living Wage. Неуспешный вызов расчета ДО"
  );

  private final CounterProcessor counterProcessor;
  private final String eventTopic;

  public CustomMetrics(@Autowired(required = false) CounterProcessor counterProcessor,
                       @Value("${app.ppsa.topic:ppsa-instance}") String eventTopic) {
    this.counterProcessor = counterProcessor;
    this.eventTopic = eventTopic;
  }

  @PostConstruct
  public void initCounters() {
    if (counterProcessor == null) {
      return;
    }
    List.of(EVENT_SEND_SUCCESS, EVENT_SEND_ERROR, LW_MODIFY_SUCCESS, LW_MODIFY_ERROR,
            LW_BALANCE_AVAILABLE_SUCCESS, LW_BALANCE_AVAILABLE_ERROR)
        .forEach(pattern -> counterProcessor.setZero(
            pattern.setTags(List.of(new CounterTagPattern(TOPIC_NAME, eventTopic)))
        ));
  }
}
