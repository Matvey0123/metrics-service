package com.mtp.metrics.service.ratelimiter;

import jakarta.servlet.http.HttpServletRequest;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;

@UtilityClass
public class RateLimiterUtils {

    public static final String POST_METRICS_RATE_LIMITER_NAME = "postMetricsRateLimiter";
    public static final String GET_METRICS_RATE_LIMITER_NAME = "getMetricsRateLimiter";

    public static String requestToRateLimiterName(HttpServletRequest request) {
        var method = request.getMethod().toLowerCase();
        var path = StringUtils.capitalize(request.getServletPath().substring(1));
        return method + path + "RateLimiter";
    }
}
