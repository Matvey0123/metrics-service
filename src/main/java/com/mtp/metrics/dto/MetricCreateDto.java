package com.mtp.metrics.dto;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MetricCreateDto {
    private String clientId;
    private Instant timestamp;
    private BigDecimal value;
    private JsonNode payload;
}
