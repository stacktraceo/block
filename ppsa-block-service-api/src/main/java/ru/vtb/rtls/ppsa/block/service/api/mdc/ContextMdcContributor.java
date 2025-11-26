package ru.vtb.rtls.ppsa.block.service.api.mdc;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import ru.vtb.ppsa.block.model.dto.blocking.request.CommonRequestDto;
import ru.vtb.ppsa.block.model.dto.blocking.request.common.CommonBlockingRequestDataDto;
import ru.vtb.rtls.ppsa.observability.log.spi.MdcContributor;

import static ru.vtb.ppsa.block.util.RequestConstants.Header.X_MDM_ID;
import static ru.vtb.rtls.ppsa.observability.log.util.MdcKeys.MDM_ID;
import static ru.vtb.rtls.ppsa.observability.log.util.MdcKeys.PI_ID;

@Component
public class ContextMdcContributor implements MdcContributor {

  @Override
  public void contributeFromRequest(Object body, HttpServletRequest request) {
    String mdmId = request.getHeader(X_MDM_ID);
    if (body instanceof CommonRequestDto<?> req && req.getData() instanceof CommonBlockingRequestDataDto block) {
      MDC.put(PI_ID, block.getId());
    }
    MDC.put(MDM_ID, mdmId);
  }
}
