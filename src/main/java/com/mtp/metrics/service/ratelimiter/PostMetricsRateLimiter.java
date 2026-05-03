package com.mtp.metrics.service.ratelimiter;

import com.github.benmanes.caffeine.cache.Cache;
import io.github.bucket4j.Bucket;
import lombok.RequiredArgsConstructor;

import java.util.function.Supplier;

@RequiredArgsConstructor
public class PostMetricsRateLimiter implements RateLimiter {

    private static final String ENDPOINT_KEY_PREFIX = "POST:/metrics:";

    private final Bucket globalBucket;
    private final Cache<String, Bucket> perClientBuckets;
    private final Supplier<Bucket> perClientBucketSupplier;

    @Override
    public boolean allow(String clientId) {
        if (!globalBucket.tryConsume(1)) {
            return false;
        }
        return perClientBucket(ENDPOINT_KEY_PREFIX + clientId).tryConsume(1);
    }

    private Bucket perClientBucket(String key) {
        return perClientBuckets.get(key, ignored -> perClientBucketSupplier.get());
    }
}
