package ru.vtb.rtls.ppsa.block.service.api.metric;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.vtb.rtls.ppsa.observability.metrics.infrastructure.util.MethodMetrics;
import ru.vtb.rtls.ppsa.observability.metrics.infrastructure.util.MetricNamesInterface;
import ru.vtb.rtls.ppsa.observability.metrics.infrastructure.util.MetricType;

import java.util.List;
import java.util.Map;

import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E1600;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E1603;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E1629;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E1630;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E404;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E415;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E800;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E901;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E902;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E903;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E904;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E905;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E906;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E907;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E909;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E914;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E916;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E917;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E918;
import static ru.vtb.rtls.ppsa.block.service.api.exception.CustomBusinessError.E919;
import static ru.vtb.rtls.ppsa.observability.metrics.infrastructure.processor.MethodMetricProcessor.BUSINESS_CODE;

@Component
@RequiredArgsConstructor
public class BlockMetricNames implements MetricNamesInterface {
  private final MeterRegistry meterRegistry;

  public static final String CREATE_ARREST = "ppsa_block_create_arrest";
  public static final String CREATE_TECH_ARREST = "ppsa_block_create_tech_arrest";
  public static final String CREATE_DB = "ppsa_block_create_db";
  public static final String COURT = "ppsa_block_court";
  public static final String SUSPENSION = "ppsa_block_suspension";
  public static final String BANKRUPT = "ppsa_block_bankrupt";
  public static final String CANCEL = "ppsa_block_cancel";
  public static final String CHANGE = "ppsa_block_change";
  public static final String DKKFM = "ppsa_block_dkkfm";

  public static final String METHOD_CREATE_ARREST = "createArrest";
  public static final String METHOD_CREATE_TECH_ARREST = "createTechArrest";
  public static final String METHOD_CREATE_DB = "createDb";
  public static final String METHOD_COURT = "createCourt";
  public static final String METHOD_SUSPENSION = "createSuspension";
  public static final String METHOD_BANKRUPT = "createBankrupt";
  public static final String METHOD_CANCEL = "cancel";
  public static final String METHOD_CHANGE = "change";
  public static final String METHOD_DKKFM = "listenRequestTopic";

  private static final Map<String, List<Integer>> BUSINESS_ERROR_CODES = Map.of(
      METHOD_CREATE_ARREST, List.of(
          E404.code(), E800.code(), E901.code(), E902.code(), E903.code(),
          E914.code(), E1600.code(), E1629.code(), E1630.code()
      ),
      METHOD_CREATE_TECH_ARREST, List.of(
          E404.code(), E800.code(), E901.code(), E903.code(),
          E914.code(), E1600.code(), E1629.code(), E1630.code()
      ),
      METHOD_CREATE_DB, List.of(
          E800.code(), E901.code(), E903.code(), E914.code(), E917.code(),
          E1600.code(), E1603.code(), E1629.code(), E1630.code()
      ),
      METHOD_COURT, List.of(
          E800.code(), E901.code(), E903.code(), E914.code(),
          E1600.code(), E1629.code(), E1630.code()
      ),
      METHOD_SUSPENSION, List.of(
          E800.code(), E901.code(), E903.code(), E914.code(), E917.code(),
          E1600.code(), E1629.code(), E1630.code()
      ),
      METHOD_BANKRUPT, List.of(
          E800.code(), E901.code(), E903.code(), E914.code(), E917.code(),
          E1600.code(), E1629.code(), E1630.code()
      ),
      METHOD_CANCEL, List.of(
          E800.code(), E904.code(), E905.code(), E909.code(), E914.code(),
          E916.code(), E1600.code(), E1629.code(), E1630.code()
      ),
      METHOD_CHANGE, List.of(
          E415.code(), E800.code(), E904.code(), E905.code(), E906.code(),
          E907.code(), E909.code(), E914.code(), E916.code(),
          E1600.code(), E1629.code(), E1630.code()
      ),
      METHOD_DKKFM, List.of(
          E905.code(), E918.code(), E919.code(),
          E1600.code(), E1629.code()
      )
  );

  private static MethodMetrics buildMetrics(String prefix) {
    return new MethodMetrics(Map.of(
        MetricType.SUCCESS, prefix + "_success",
        MetricType.ERROR, prefix + "_error",
        MetricType.BUSINESS_ERROR, prefix + "_business_error",
        MetricType.TIMEOUT, prefix + "_timeout",
        MetricType.TOTAL, prefix + "_total"
    ));
  }

  private static MethodMetrics buildMetricsNoTimeout(String prefix) {
    return new MethodMetrics(Map.of(
        MetricType.SUCCESS,        prefix + "_success",
        MetricType.ERROR,          prefix + "_error",
        MetricType.BUSINESS_ERROR, prefix + "_business_error",
        MetricType.TOTAL,          prefix + "_total"
    ));
  }

  public static final Map<String, MethodMetrics> METRICS = Map.of(
      METHOD_CREATE_ARREST, buildMetrics(CREATE_ARREST),
      METHOD_CREATE_TECH_ARREST, buildMetrics(CREATE_TECH_ARREST),
      METHOD_CREATE_DB, buildMetrics(CREATE_DB),
      METHOD_COURT, buildMetrics(COURT),
      METHOD_SUSPENSION, buildMetrics(SUSPENSION),
      METHOD_BANKRUPT, buildMetrics(BANKRUPT),
      METHOD_CANCEL, buildMetrics(CANCEL),
      METHOD_CHANGE, buildMetrics(CHANGE),
      METHOD_DKKFM, buildMetricsNoTimeout(DKKFM)
  );

  @Override
  public Map<String, MethodMetrics> getMethodMetricsMap() {
    return METRICS;
  }

  @PostConstruct
  void initMetrics() {
    for (MethodMetrics methodMetrics : METRICS.values()) {
      for (Map.Entry<MetricType, String> entry : methodMetrics.metricsByMethod().entrySet()) {
        MetricType type = entry.getKey();
        String metricName = entry.getValue();
        if (type != MetricType.BUSINESS_ERROR) {
          Counter.builder(metricName).register(meterRegistry).increment(0.0);
        }
      }
    }

    for (Map.Entry<String, List<Integer>> entry : BUSINESS_ERROR_CODES.entrySet()) {
      String methodKey = entry.getKey();
      List<Integer> codes = entry.getValue();

      MethodMetrics methodMetrics = METRICS.get(methodKey);
      if (methodMetrics == null) {
        continue;
      }

      String metricName = methodMetrics.metricsByMethod().get(MetricType.BUSINESS_ERROR);
      if (metricName == null) {
        continue;
      }

      for (Integer code : codes) {
        Counter.builder(metricName)
            .tags(BUSINESS_CODE, String.valueOf(code))
            .register(meterRegistry)
            .increment(0.0);
      }
    }
  }
}
