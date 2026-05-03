package com.mtp.metrics.dto;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class MetricStatsDto {
    private Long count;
    private BigDecimal avg;
    private BigDecimal min;
    private BigDecimal max;
}
