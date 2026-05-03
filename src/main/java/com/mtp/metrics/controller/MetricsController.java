package com.mtp.metrics.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mtp.metrics.api.MetricsApi;
import com.mtp.metrics.api.model.MetricRequest;
import com.mtp.metrics.api.model.MetricsStatsResponse;
import com.mtp.metrics.mapper.MetricMapper;
import com.mtp.metrics.service.MetricsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@RestController
@RequiredArgsConstructor
public class MetricsController implements MetricsApi {

    private final MetricsService metricsService;
    private final MetricMapper metricMapper;
    private final ObjectMapper objectMapper;

    @Override
    public ResponseEntity<Void> createMetric(@Valid MetricRequest request) {
        var dto = metricMapper.metricRequestToCreateDto(request, objectMapper);
        metricsService.save(dto);
        return ResponseEntity.status(201).build();
    }

    @Override
    public ResponseEntity<MetricsStatsResponse> getMetricsStats(OffsetDateTime from, OffsetDateTime to) {
        if (from.isAfter(to)) {
            throw new ResponseStatusException(BAD_REQUEST, "From date must be less than or equal to to date");
        }
        var stats = metricsService.aggregate(from.toInstant(), to.toInstant());
        var responseBody = metricMapper.metricStatsToResponse(stats);
        return ResponseEntity.ok(responseBody);
    }
}
