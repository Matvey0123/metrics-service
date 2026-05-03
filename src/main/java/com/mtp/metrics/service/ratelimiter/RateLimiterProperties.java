package com.mtp.metrics.service.ratelimiter;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Slf4j
@Getter
@Setter
@ToString
@Component
@ConfigurationProperties("rate-limiter")
public class RateLimiterProperties {

    private int maxRequestsGlobalPostMetrics;
    private int periodGlobalSecondsPostMetrics;

    private int maxRequestsPerClientPostMetrics;
    private int periodPerClientSecondsPostMetrics;

    private int maxRequestsPerClientGetMetrics;
    private int periodPerClientSecondsGetMetrics;
}
