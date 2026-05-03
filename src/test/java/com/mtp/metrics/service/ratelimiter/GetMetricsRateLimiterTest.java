package com.mtp.metrics.service.ratelimiter;

import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class GetMetricsRateLimiterTest {

    @Test
    void shouldRejectWhenClientBucketIsExceeded() {
        //given
        var cache = Caffeine.newBuilder().maximumSize(100).<String, Bucket>build();
        var rateLimiter = new GetMetricsRateLimiter(
                cache,
                () -> Bucket.builder().addLimit(Bandwidth.classic(1, Refill.greedy(1, Duration.ofDays(1)))).build()
        );
        //when
        //then
        assertThat(rateLimiter.allow("client-1")).isTrue();
        assertThat(rateLimiter.allow("client-1")).isFalse();
    }

    @Test
    void shouldKeepBucketsSeparatePerClient() {
        //given
        var cache = Caffeine.newBuilder().maximumSize(100).<String, Bucket>build();
        var rateLimiter = new GetMetricsRateLimiter(
                cache,
                () -> Bucket.builder().addLimit(Bandwidth.classic(1, Refill.greedy(1, Duration.ofDays(1)))).build()
        );
        //when
        //then
        assertThat(rateLimiter.allow("client-1")).isTrue();
        assertThat(rateLimiter.allow("client-2")).isTrue();
        assertThat(rateLimiter.allow("client-1")).isFalse();
        assertThat(rateLimiter.allow("client-2")).isFalse();
    }
}
