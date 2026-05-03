package com.mtp.metrics.service.ratelimiter;

import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class PostMetricsRateLimiterTest {

    @Test
    void shouldAllowWhenGlobalAndClientBucketsHaveCapacity() {
        //given
        var globalBucket = Bucket.builder()
                .addLimit(Bandwidth.classic(10, Refill.greedy(10, Duration.ofSeconds(1))))
                .build();
        var cache = Caffeine.newBuilder().maximumSize(100).<String, Bucket>build();
        var rateLimiter = new PostMetricsRateLimiter(
                globalBucket,
                cache,
                () -> Bucket.builder().addLimit(Bandwidth.classic(10, Refill.greedy(10, Duration.ofSeconds(1)))).build()
        );
        //when
        //then
        assertThat(rateLimiter.allow("client-1")).isTrue();
    }

    @Test
    void shouldRejectWhenGlobalBucketIsExceeded() {
        //given
        var globalBucket = Bucket.builder()
                .addLimit(Bandwidth.classic(1, Refill.greedy(1, Duration.ofDays(1))))
                .build();
        var cache = Caffeine.newBuilder().maximumSize(100).<String, Bucket>build();
        var rateLimiter = new PostMetricsRateLimiter(
                globalBucket,
                cache,
                () -> Bucket.builder().addLimit(Bandwidth.classic(10, Refill.greedy(10, Duration.ofDays(1)))).build()
        );
        //when
        //then
        assertThat(rateLimiter.allow("client-1")).isTrue();
        assertThat(rateLimiter.allow("client-1")).isFalse();
    }

    @Test
    void shouldRejectWhenClientBucketIsExceeded() {
        //given
        var globalBucket = Bucket.builder()
                .addLimit(Bandwidth.classic(10, Refill.greedy(10, Duration.ofDays(1))))
                .build();
        var cache = Caffeine.newBuilder().maximumSize(100).<String, Bucket>build();
        var rateLimiter = new PostMetricsRateLimiter(
                globalBucket,
                cache,
                () -> Bucket.builder().addLimit(Bandwidth.classic(1, Refill.greedy(1, Duration.ofDays(1)))).build()
        );
        //when
        //then
        assertThat(rateLimiter.allow("client-1")).isTrue();
        assertThat(rateLimiter.allow("client-1")).isFalse();
    }
}
