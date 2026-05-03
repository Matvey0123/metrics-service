package com.mtp.metrics.service;

import com.mtp.metrics.dto.MetricCreateDto;
import com.mtp.metrics.dto.MetricStatsDto;
import com.mtp.metrics.mapper.MetricMapper;
import com.mtp.metrics.repository.MetricRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class MetricsService {

    private final MetricRepository metricRepository;
    private final MetricMapper metricMapper;

    @Transactional
    public void save(MetricCreateDto dto) {
        var metric = metricMapper.metricCreateDtoToEntity(dto);
        metricRepository.save(metric);
    }

    @Transactional(readOnly = true)
    public MetricStatsDto aggregate(Instant from, Instant to) {
        var projection = metricRepository.aggregateByRange(from, to);
        return metricMapper.metricStatsProjectionToDto(projection);
    }
}
