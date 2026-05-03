package com.mtp.metrics.service.ratelimiter;

public interface RateLimiter {

    boolean allow(String clientId);
}
