package ru.vtb.rtls.ppsa.block.service.api.configuration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;
import ru.vtb.rtls.ppsa.ppsalogicmodel.Event;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

@Slf4j
public class TestData {
  private final ObjectMapper mapper = JsonMapper.builder()
      .addModule(new JavaTimeModule())
      .build();
  public final Event EVENT_LDM_NOMA = createEventLdm("");
  public final Event EVENT_LDM_MILM = createEventLdm("_without_benefeciary");

  private Event createEventLdm(String suffix) {
    Path path = Path.of("src", "test", "resources",
        "test_data_registers_and_pi" + suffix + ".json");
    try (InputStream inputStream = Files.newInputStream(path)) {

      return mapper.readValue(inputStream, Event.class);
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }
}
