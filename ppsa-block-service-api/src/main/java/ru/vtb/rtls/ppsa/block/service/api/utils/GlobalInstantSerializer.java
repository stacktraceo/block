package ru.vtb.rtls.ppsa.block.service.api.utils;

import com.fasterxml.jackson.datatype.jsr310.ser.InstantSerializer;

import java.io.Serial;
import java.time.format.DateTimeFormatter;

public class GlobalInstantSerializer extends InstantSerializer {
  @Serial
  private static final long serialVersionUID = 1L;

  public GlobalInstantSerializer(DateTimeFormatter formatter) {
    super(InstantSerializer.INSTANCE, false, false, formatter);
  }
}
