package ru.vtb.rtls.ppsa.block.service.api.configuration;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.util.UUID;

import static ru.vtb.rtls.ppsa.block.service.api.utils.Constant.X_CALL_ID;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constant.X_CALL_ID_VALUE;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constant.X_INITIATOR_HOST;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constant.X_INITIATOR_HOST_VALUE;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constant.X_INITIATOR_SERVICE;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constant.X_INITIATOR_SERVICE_VALUE;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constant.X_MDM_ID;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constant.X_MDM_ID_VALUE;
import static ru.vtb.rtls.ppsa.block.service.api.utils.Constant.X_MESSAGE_ID;

public class HelperCreateHeaders {
  public static HttpHeaders createHeader(String messageId) {
    HttpHeaders headers = new HttpHeaders();
    headers.set(X_MDM_ID, X_MDM_ID_VALUE);
    headers.set(X_MESSAGE_ID, messageId);
    headers.set(X_CALL_ID, X_CALL_ID_VALUE);
    headers.set(X_INITIATOR_SERVICE, X_INITIATOR_SERVICE_VALUE);
    headers.set(X_INITIATOR_HOST, X_INITIATOR_HOST_VALUE);
    headers.setContentType(MediaType.APPLICATION_JSON);
    return headers;
  }

  public static HttpHeaders createHeader() {
    return createHeader(UUID.randomUUID().toString());
  }
}
