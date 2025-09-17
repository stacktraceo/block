package ru.vtb.rtls.ppsa.block.service.api.configuration.properties;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "dkkfm")
@Getter
@Setter
@Accessors(chain = false)
public class DkkfmProperties {
  private boolean enabled;
  private String requestTopic;
  private String responseTopic;
  private String responseAcknowledgmentTopic;
  private KafkaProperties kafka;
  @NotNull
  private OutboxData outbox;

  @Data
  public static class OutboxData {

    @NotBlank
    private String direction;

    private String topicError;
  }

}
