package ru.vtb.rtls.ppsa.block.service.api.app;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.stereotype.Component;
import ru.vtb.rtls.ppsa.observability.audit.annotation.SingleMessageAuditProcess;

import java.util.concurrent.atomic.AtomicBoolean;

@Component
@Slf4j
@RequiredArgsConstructor
public class ContextClosedEventListener implements ApplicationListener<ContextClosedEvent> {
  private final AtomicBoolean isApplicationStarted;

  @SingleMessageAuditProcess("PPSA_BLOCK_STOP")
  @Override
  public void onApplicationEvent(ContextClosedEvent event) {
    log.debug("Сервис ppsa-block остановился");
    isApplicationStarted.set(false);
  }
}
