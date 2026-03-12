package com.library.ratelimit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.library.model.dto.response.ApiError;
import io.github.bucket4j.*;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Token-bucket rate limiter — runs before any controller logic.
 *
 * Per-user when authenticated, per-IP when anonymous.
 * Tighter limits on /bulk and /auth endpoints.
 * Returns 429 with Retry-After header so well-behaved clients back off correctly.
 *
 * NOTE: ConcurrentHashMap only works for single-instance deployments.
 * In a distributed system, replace with Redis-backed Bucket4j:
 *   ProxyManager<String> proxyManager = Bucket4jRedis.entryProcessorBased(redissonClient).build();
 */
@Component
@Order(1)
@RequiredArgsConstructor
@Slf4j
public class RateLimitFilter extends OncePerRequestFilter {

    private final ObjectMapper objectMapper;

    @Value("${rate-limit.default.capacity:100}")
    private int defaultCapacity;

    @Value("${rate-limit.bulk.capacity:10}")
    private int bulkCapacity;

    @Value("${rate-limit.auth.capacity:5}")
    private int authCapacity;

    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                     HttpServletResponse response,
                                     FilterChain chain) throws IOException, ServletException {

        String clientKey = resolveClientKey(request);
        int capacity = resolveCapacity(request.getRequestURI());
        Bucket bucket = buckets.computeIfAbsent(clientKey, k -> buildBucket(capacity));

        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);

        response.setHeader("X-RateLimit-Limit", String.valueOf(capacity));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(probe.getRemainingTokens()));

        if (probe.isConsumed()) {
            chain.doFilter(request, response);
        } else {
            long retryAfterSeconds = probe.getNanosToWaitForRefill() / 1_000_000_000;
            response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
            response.setContentType("application/json");
            response.setStatus(429);

            log.warn("Rate limit exceeded: key={} uri={}", clientKey, request.getRequestURI());

            response.getWriter().write(objectMapper.writeValueAsString(
                ApiError.of(429, "TOO_MANY_REQUESTS",
                    "Rate limit exceeded. Retry after " + retryAfterSeconds + " seconds.",
                    request.getRequestURI())));
        }
    }

    private String resolveClientKey(HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
            return "user:" + auth.getName();
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return "ip:" + forwarded.split(",")[0].trim();
        }
        return "ip:" + request.getRemoteAddr();
    }

    private int resolveCapacity(String uri) {
        if (uri.contains("/bulk"))        return bulkCapacity;
        if (uri.contains("/api/v1/auth")) return authCapacity;
        return defaultCapacity;
    }

    private Bucket buildBucket(int capacity) {
        return Bucket.builder()
            .addLimit(Bandwidth.classic(capacity, Refill.greedy(capacity, Duration.ofMinutes(1))))
            .build();
    }
}
