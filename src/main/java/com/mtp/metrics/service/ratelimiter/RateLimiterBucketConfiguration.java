package com.mtp.metrics.service.ratelimiter;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.function.Supplier;

import static com.mtp.metrics.service.ratelimiter.RateLimiterUtils.GET_METRICS_RATE_LIMITER_NAME;
import static com.mtp.metrics.service.ratelimiter.RateLimiterUtils.POST_METRICS_RATE_LIMITER_NAME;

@Configuration
public class RateLimiterBucketConfiguration {

    @Bean
    public Cache<String, Bucket> rateLimiterCache(
            @Value("${client-cache.max-size}") int clientCacheMaxSize
    ) {
        return Caffeine.newBuilder()
                .maximumSize(clientCacheMaxSize)
                .build();
    }

    @Bean(POST_METRICS_RATE_LIMITER_NAME)
    public RateLimiter postMetricsRateLimiter(
            Cache<String, Bucket> rateLimiterCache,
            RateLimiterProperties properties
    ) {
        var globalBucket = buildGlobalBucket(properties);
        Supplier<Bucket> perClientBucketSupplier = () -> Bucket.builder()
                .addLimit(Bandwidth.builder()
                        .capacity(properties.getMaxRequestsPerClientPostMetrics())
                        .refillIntervally(properties.getMaxRequestsPerClientPostMetrics(), Duration.ofSeconds(properties.getPeriodPerClientSecondsPostMetrics()))
                        .build())
                .build();
        return new PostMetricsRateLimiter(globalBucket, rateLimiterCache, perClientBucketSupplier);
    }

    @Bean(GET_METRICS_RATE_LIMITER_NAME)
    public RateLimiter getMetricsRateLimiter(
            Cache<String, Bucket> rateLimiterCache,
            RateLimiterProperties properties
    ) {
        Supplier<Bucket> perClientBucketSupplier = () -> Bucket.builder()
                .addLimit(Bandwidth.builder()
                        .capacity(properties.getMaxRequestsPerClientGetMetrics())
                        .refillIntervally(properties.getMaxRequestsPerClientGetMetrics(), Duration.ofSeconds(properties.getPeriodPerClientSecondsGetMetrics()))
                        .build())
                .build();
        return new GetMetricsRateLimiter(rateLimiterCache, perClientBucketSupplier);
    }

    private Bucket buildGlobalBucket(RateLimiterProperties properties) {
        return Bucket.builder()
                .addLimit(Bandwidth.builder()
                        .capacity(properties.getMaxRequestsGlobalPostMetrics())
                        .refillIntervally(properties.getMaxRequestsGlobalPostMetrics(), Duration.ofSeconds(properties.getPeriodGlobalSecondsPostMetrics()))
                        .build())
                .build();
    }
}
