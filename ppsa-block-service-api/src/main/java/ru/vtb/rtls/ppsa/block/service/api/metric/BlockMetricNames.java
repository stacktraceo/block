package ru.vtb.rtls.ppsa.block.service.api.metric;

import org.springframework.stereotype.Component;
import ru.vtb.rtls.ppsa.observability.metrics.infrastructure.util.MethodMetrics;
import ru.vtb.rtls.ppsa.observability.metrics.infrastructure.util.MetricNamesInterface;
import ru.vtb.rtls.ppsa.observability.metrics.infrastructure.util.MetricType;

import java.util.Map;

@Component
public class BlockMetricNames implements MetricNamesInterface {
  public static final String CREATE_ARREST = "ppsa_block_create_arrest";
  public static final String CREATE_TECH_ARREST = "ppsa_block_create_tech_arrest";
  public static final String CREATE_DB = "ppsa_block_create_db";
  public static final String COURT = "ppsa_block_court";
  public static final String SUSPENSION = "ppsa_block_suspension";
  public static final String BANKRUPT = "ppsa_block_bankrupt";
  public static final String CANCEL = "ppsa_block_cancel";
  public static final String CHANGE = "ppsa_block_change";

  private static MethodMetrics buildMetrics(String prefix) {
    return new MethodMetrics(Map.of(
        MetricType.SUCCESS, prefix + "_success",
        MetricType.ERROR, prefix + "_error",
        MetricType.TIMEOUT, prefix + "_timeout",
        MetricType.TOTAL, prefix + "_total"
    ));
  }

  private static final Map<String, MethodMetrics> METRICS = Map.of(
      "createArrest", buildMetrics(CREATE_ARREST),
      "createTechArrest", buildMetrics(CREATE_TECH_ARREST),
      "createDb", buildMetrics(CREATE_DB),
      "court", buildMetrics(COURT),
      "suspension", buildMetrics(SUSPENSION),
      "bankrupt", buildMetrics(BANKRUPT),
      "cancel", buildMetrics(CANCEL),
      "change", buildMetrics(CHANGE)
  );

  @Override
  public Map<String, MethodMetrics> getMethodMetricsMap() {
    return METRICS;
  }
}
