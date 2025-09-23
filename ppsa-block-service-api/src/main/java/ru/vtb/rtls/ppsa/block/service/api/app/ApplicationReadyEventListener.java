package ru.vtb.rtls.ppsa.block.service.api.app;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;
import ru.vtb.rtls.ppsa.observability.audit.annotation.SingleMessageAuditProcess;

import java.util.concurrent.atomic.AtomicBoolean;

@Component
@Slf4j
@RequiredArgsConstructor
public class ApplicationReadyEventListener implements ApplicationListener<ApplicationReadyEvent> {
  private final AtomicBoolean isApplicationStarted;

  @SingleMessageAuditProcess("PPSA_BLOCK_START")
  @Override
  public void onApplicationEvent(ApplicationReadyEvent event) {
    log.info("Сервис ppsa-block запустился");
    isApplicationStarted.set(true);
  }

}
