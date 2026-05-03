package com.mtp.metrics.mapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.mtp.metrics.api.model.MetricRequest;
import com.mtp.metrics.api.model.MetricsStatsResponse;
import com.mtp.metrics.dto.MetricCreateDto;
import com.mtp.metrics.dto.MetricStatsDto;
import com.mtp.metrics.model.Metric;
import com.mtp.metrics.repository.MetricsStatsProjection;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MetricMapperTest {

    private final MetricMapper mapper = new MetricMapperImpl();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldConvertMetricCreateDtoToEntity() {
        //given
        var ts = Instant.parse("2024-01-15T12:00:00Z");
        var payload = JsonNodeFactory.instance.objectNode().put("traceId", "abc");
        var dto = new MetricCreateDto("client-1", ts, new BigDecimal("1.5"), payload);
        //when
        var entity = mapper.metricCreateDtoToEntity(dto);
        //then
        assertThat(entity.getId()).isNull();
        assertThat(entity.getClientId()).isEqualTo("client-1");
        assertThat(entity.getTimestamp()).isEqualTo(ts);
        assertThat(entity.getValue()).isEqualByComparingTo("1.5");
        assertThat(entity.getPayload()).isEqualTo(payload);
    }

    @Test
    void shouldConvertMetricStatsToResponse() {
        //given
        var dto = new MetricStatsDto();
        dto.setCount(10L);
        dto.setAvg(new BigDecimal("2.25"));
        dto.setMin(BigDecimal.ONE);
        dto.setMax(new BigDecimal("5"));
        //when
        var response = mapper.metricStatsToResponse(dto);
        //then
        assertThat(response.getCount()).isEqualTo(10L);
        assertThat(response.getAvg()).isEqualByComparingTo("2.25");
        assertThat(response.getMin()).isEqualByComparingTo(BigDecimal.ONE);
        assertThat(response.getMax()).isEqualByComparingTo("5");
    }

    @Test
    void shouldConvertMetricStatsProjectionToDto() {
        //given
        var projection = new MetricsStatsProjection() {
            @Override
            public Long getCount() {
                return 3L;
            }

            @Override
            public Double getAvg() {
                return 4.5;
            }

            @Override
            public BigDecimal getMin() {
                return new BigDecimal("2");
            }

            @Override
            public BigDecimal getMax() {
                return new BigDecimal("9");
            }
        };
        //when
        var dto = mapper.metricStatsProjectionToDto(projection);
        //then
        assertThat(dto.getCount()).isEqualTo(3L);
        assertThat(dto.getAvg()).isEqualByComparingTo("4.5");
        assertThat(dto.getMin()).isEqualByComparingTo("2");
        assertThat(dto.getMax()).isEqualByComparingTo("9");
    }

    @Test
    void shouldConvertMetricStatsProjectionToDtoWhenAggregatesAreNull() {
        //given
        var projection = new MetricsStatsProjection() {
            @Override
            public Long getCount() {
                return 0L;
            }

            @Override
            public Double getAvg() {
                return null;
            }

            @Override
            public BigDecimal getMin() {
                return null;
            }

            @Override
            public BigDecimal getMax() {
                return null;
            }
        };
        //when
        var dto = mapper.metricStatsProjectionToDto(projection);
        //then
        assertThat(dto.getCount()).isZero();
        assertThat(dto.getAvg()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(dto.getMin()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(dto.getMax()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void shouldConvertMetricRequestToCreateDto() {
        //given
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("my-client", null, null));
        var ts = OffsetDateTime.of(2024, 6, 1, 10, 30, 0, 0, ZoneOffset.ofHours(3));
        var payload = new HashMap<String, Object>();
        payload.put("k", 1);
        payload.put("nested", Map.of("x", true));
        var request = new MetricRequest(ts, new BigDecimal("3.25"), payload);
        //when
        var dto = mapper.metricRequestToCreateDto(request, objectMapper);
        //then
        assertThat(dto.getClientId()).isEqualTo("my-client");
        assertThat(dto.getTimestamp()).isEqualTo(ts.toInstant());
        assertThat(dto.getValue()).isEqualByComparingTo("3.25");
        assertThat(dto.getPayload().isObject()).isTrue();
        assertThat(dto.getPayload().get("k").asInt()).isEqualTo(1);
        assertThat(dto.getPayload().get("nested").get("x").asBoolean()).isTrue();
    }

    @Test
    void shouldErrorUponNoAuthenticatedClient() {
        //given
        var request = new MetricRequest(
                OffsetDateTime.now(ZoneOffset.UTC),
                BigDecimal.ONE,
                Map.of());
        //when
        //then
        assertThatThrownBy(() -> mapper.metricRequestToCreateDto(request, objectMapper))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex ->
                        assertThat(ex.getReason()).isEqualTo("Missing authenticated client"));
    }
}
