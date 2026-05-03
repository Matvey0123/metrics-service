package com.mtp.metrics.service.ratelimiter;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RateLimiterUtilsTest {

    @Test
    void shouldConvertRequestToRateLimiterName() {
        //given
        var request = mock(HttpServletRequest.class);
        when(request.getMethod()).thenReturn("POST");
        when(request.getServletPath()).thenReturn("/metrics");
        //when
        var result = RateLimiterUtils.requestToRateLimiterName(request);
        //then
        assertThat(result).isEqualTo("postMetricsRateLimiter");
    }

}