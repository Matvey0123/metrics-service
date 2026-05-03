package com.mtp.metrics.mapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mtp.metrics.api.model.MetricRequest;
import com.mtp.metrics.api.model.MetricsStatsResponse;
import com.mtp.metrics.dto.MetricCreateDto;
import com.mtp.metrics.dto.MetricStatsDto;
import com.mtp.metrics.model.Metric;
import com.mtp.metrics.repository.MetricsStatsProjection;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Mapper(componentModel = "spring")
public interface MetricMapper {

    Metric metricCreateDtoToEntity(MetricCreateDto source);

    MetricsStatsResponse metricStatsToResponse(MetricStatsDto source);

    @Mapping(target = "avg", source = "avg", defaultExpression = "java(java.math.BigDecimal.ZERO)")
    @Mapping(target = "min", source = "min", defaultExpression = "java(java.math.BigDecimal.ZERO)")
    @Mapping(target = "max", source = "max", defaultExpression = "java(java.math.BigDecimal.ZERO)")
    MetricStatsDto metricStatsProjectionToDto(MetricsStatsProjection source);

    default MetricCreateDto metricRequestToCreateDto(MetricRequest source, @Context ObjectMapper objectMapper) {
        var clientId = getCurrentClientId();
        return new MetricCreateDto(
                clientId,
                source.getTimestamp().toInstant(),
                source.getValue(),
                objectMapper.valueToTree(source.getPayload())
        );
    }

    private String getCurrentClientId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(BAD_REQUEST, "Missing authenticated client");
        }
        return authentication.getName();
    }
}
