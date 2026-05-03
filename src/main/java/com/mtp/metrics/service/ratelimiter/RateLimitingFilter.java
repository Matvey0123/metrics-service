package com.mtp.metrics.service.ratelimiter;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import com.mtp.metrics.api.model.ErrorResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.Map;

import static com.mtp.metrics.service.ratelimiter.RateLimiterUtils.requestToRateLimiterName;

@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final String ENDPOINT_TO_FILTER = "/metrics";

    private final ObjectMapper objectMapper;
    private final Map<String, RateLimiter> rateLimiterMap;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !ENDPOINT_TO_FILTER.equals(request.getServletPath());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            filterChain.doFilter(request, response);
            return;
        }

        var clientId = authentication.getName();
        var allowed = true;
        var rateLimiterName = requestToRateLimiterName(request);
        var rateLimiter = rateLimiterMap.get(rateLimiterName);
        if (rateLimiter != null) {
            allowed = rateLimiter.allow(clientId);
            log.debug("Rate limiter for endpoint {} {}, name = {}, allow = {}", request.getMethod(),
                    request.getServletPath(), rateLimiterName, allowed);
        } else {
            log.debug("No rate limiter for endpoint {} {}", request.getMethod(), request.getServletPath());
        }

        if (!allowed) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            var errorBody = new ErrorResponse("Rate limit exceeded", OffsetDateTime.now());
            response.getWriter().write(objectMapper.writeValueAsString(errorBody));
            return;
        }
        filterChain.doFilter(request, response);
    }
}
