package ru.vtb.rtls.ppsa.block.service.api.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Component
@RequiredArgsConstructor
public final class ObjectUtils {
  private final ObjectMapper objectMapper;

  @SuppressWarnings("unchecked")
  @SneakyThrows
  public <T> T clone(T source) {
    return objectMapper.readValue(objectMapper.writeValueAsString(source), (Class<T>) source.getClass());
  }

  @SneakyThrows
  public String getStringFromObject(Object object) {
    return objectMapper.writeValueAsString(object);
  }

  public Instant nullSafeInstant(LocalDateTime localDateTime) {
    return localDateTime == null ? null : localDateTime.atZone(ZoneOffset.UTC).toInstant();
  }

  public Instant nullSafeInstant(LocalDate localDateTime) {
    return localDateTime == null ? null : localDateTime.atStartOfDay().atZone(ZoneOffset.UTC).toInstant();
  }
}
