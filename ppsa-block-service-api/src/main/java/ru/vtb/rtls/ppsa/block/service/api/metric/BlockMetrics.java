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
public final class BlockMetrics {

  public static final String TOPIC_KEY = "topic";

  public static final CounterPattern SUCCESS_SEND = new CounterPattern(
      "ppsa_block_kafka_send_success",
      "Количество сообщений, которые были успешно отправлены в Kafka"
  );

  public static final CounterPattern UNSUCCESS_SEND = new CounterPattern(
      "ppsa_block_kafka_send_error",
      "Количество сообщений, которые не были доставлены в Kafka"
  );

  private final CounterProcessor counterProcessor;
  private final String eventTopic;

  public BlockMetrics(@Autowired(required = false) CounterProcessor counterProcessor,
                      @Value("${app.ppsa.topic:ppsa-instance}") String eventTopic) {
    this.counterProcessor = counterProcessor;
    this.eventTopic = eventTopic;
  }

  @PostConstruct
  public void initCounters() {
    if (counterProcessor == null) {
      return;
    }
    List.of(SUCCESS_SEND, UNSUCCESS_SEND).forEach(pattern -> {
      counterProcessor.setZero(
          pattern.setTags(List.of(new CounterTagPattern(TOPIC_KEY, eventTopic)))
      );
    });
  }
}
