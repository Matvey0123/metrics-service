package com.mtp.metrics.repository;

import java.math.BigDecimal;

public interface MetricsStatsProjection {

    Long getCount();

    Double getAvg();

    BigDecimal getMin();

    BigDecimal getMax();
}
