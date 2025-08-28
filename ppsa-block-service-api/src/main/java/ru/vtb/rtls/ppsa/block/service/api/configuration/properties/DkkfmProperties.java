package ru.vtb.rtls.ppsa.block.service.api.configuration.properties;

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

}
