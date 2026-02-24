package ru.vtb.rtls.ppsa.block.service.api.audit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ru.vtb.omni.audit.kafka.sender.context.servlet.ServletLocalAuditEventSender;
import ru.vtb.omni.audit.lib.api.enums.AudLibEventClass;
import ru.vtb.omni.audit.lib.api.event.audit.ContextAuditEvent;
import ru.vtb.ppsa.block.model.dto.blocking.response.BlockingResponseDto;
import ru.vtb.rtls.ppsa.block.service.api.configuration.BaseApplicationTest;
import ru.vtb.rtls.ppsa.block.service.api.facade.BlockingServiceFacade;
import ru.vtb.rtls.ppsa.block.service.api.service.EventBuilderService;
import ru.vtb.rtls.ppsa.dbmodel.collector.CommonEntityCollectorFactory;
import ru.vtb.rtls.ppsa.observability.exception.BusinessServiceException;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static ru.vtb.rtls.ppsa.block.service.api.configuration.HelperCreateHeaders.createHeader;


@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {
    "audit.enabled=true",
    "audit.local-mode=true"
})
class BlockingControllerAuditTest extends BaseApplicationTest {

  private static final String AUTH_TOKEN =
      "eyJ0eXAiOiJKV1QiLCJhbGciOiJIUzI1NiJ9.eyJpc3MiOiJPbmxpbmUgSldUIEJ1aWxkZXIiLCJpYXQiOjE3MTAzMzMyNzEsImV4cCI6MTc0MTg2OTI3MSwiYXVkIjoid3d3LmV4YW1wbGUuY29tIiwic3ViIjoianJvY2tldEBleGFtcGxlLmNvbSIsImNoYW5uZWwiOiJzb21lQ2hhbmVsIn0.o2mJrNsBnWhDVZSbv4MYvotRWwVmJuiK7GKTNHdZY6Q";

  @Autowired
  private TestRestTemplate template;

  @MockitoBean
  private ServletLocalAuditEventSender auditEventSender;

  @MockitoBean
  private BlockingServiceFacade blockingServiceFacade;

  @MockitoBean
  private EventBuilderService eventBuilderService;

  @MockitoBean
  private CommonEntityCollectorFactory commonEntityCollectorFactory;

  @Test
  @DisplayName("Аудит: SUCCESS при createTechArrest")
  void shouldSendSuccessAudit_onCreateTechArrest() {
    when(blockingServiceFacade.createTechArrest(any()))
        .thenReturn(new BlockingResponseDto());
    HttpHeaders headers = createHeader(UUID.randomUUID().toString());
    headers.setBearerAuth(AUTH_TOKEN);
    String requestJson = loadJson("data/BlockingTest/TechArrestRequestDto.json");

    ResponseEntity<String> resp = template.exchange(
        "/blocking/createTechArrest", HttpMethod.POST, new HttpEntity<>(requestJson, headers), String.class);

    assertThat(resp.getStatusCode().is2xxSuccessful()).isTrue();

    ArgumentCaptor<ContextAuditEvent> captor = ArgumentCaptor.forClass(ContextAuditEvent.class);
    verify(auditEventSender, timeout(1500).atLeastOnce()).sendEvent(any(), captor.capture());

    assertThat(captor.getAllValues())
        .anySatisfy(ev -> {
          assertThat(ev.getCode()).isEqualTo("PPSA_BLOCK_CREATE_TECHARREST");
          assertThat(ev.getAudLibEventClass()).isEqualTo(AudLibEventClass.SUCCESS);
          assertThat(ev.getMessage()).contains("mdmId:").contains("prodInstId:");
        });
  }

  @Test
  @DisplayName("Аудит: FAILURE при createTechArrest (бизнес-ошибка)")
  void shouldSendFailureAudit_onCreateTechArrestFail() {
    String requestJson = loadJson("data/BlockingTest/TechArrestRequestDto.json");

    when(blockingServiceFacade.createTechArrest(any()))
        .thenThrow(new BusinessServiceException(
            800, "Имитация бизнес-ошибки"));

    HttpHeaders headers = createHeader(UUID.randomUUID().toString());
    headers.setBearerAuth(AUTH_TOKEN);

    ResponseEntity<String> resp = template.exchange(
        "/blocking/createTechArrest",
        HttpMethod.POST,
        new HttpEntity<>(requestJson, headers),
        String.class
    );

    assertThat(resp.getStatusCode().is4xxClientError() || resp.getStatusCode().is5xxServerError()).isTrue();

    ArgumentCaptor<ContextAuditEvent> captor = ArgumentCaptor.forClass(ContextAuditEvent.class);
    verify(auditEventSender, timeout(1500).atLeastOnce()).sendEvent(any(), captor.capture());

    assertThat(captor.getAllValues())
        .anySatisfy(ev -> {
          assertThat(ev.getCode()).isEqualTo("PPSA_BLOCK_CREATE_TECHARREST");
          assertThat(ev.getAudLibEventClass()).isEqualTo(AudLibEventClass.FAILURE);
          assertThat(ev.getMessage()).contains("mdmId:").contains("prodInstId:");
        });
  }
}
