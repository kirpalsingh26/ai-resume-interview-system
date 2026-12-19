package com.estimateai.security;

import com.estimateai.common.web.ApiErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory rate limiter with Redis-backed counter when Redis is available.
 * Auth endpoints are limited more strictly than general API traffic.
 */
@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;
    private final ObjectProvider<StringRedisTemplate> redis;
    private final com.estimateai.config.AppProperties properties;

    public RateLimitFilter(ObjectMapper objectMapper, ObjectProvider<StringRedisTemplate> redis, com.estimateai.config.AppProperties properties) {
        this.objectMapper = objectMapper;
        this.redis = redis;
        this.properties = properties;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        if (path.startsWith("/health") || path.startsWith("/ready") || path.startsWith("/actuator")) {
            filterChain.doFilter(request, response);
            return;
        }
        int limit = path.startsWith("/api/v1/auth/")
                ? properties.rateLimit().authPerMinute()
                : properties.rateLimit().apiPerMinute();
        String key = request.getRemoteAddr() + ":" + (path.startsWith("/api/v1/auth/") ? "auth" : "api");

        if (!tryConsume(key, limit)) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(response.getOutputStream(),
                    ApiErrorResponse.of("RATE_LIMITED", "Too many requests. Please wait and try again.", Map.of()));
            return;
        }
        filterChain.doFilter(request, response);
    }

    private boolean tryConsume(String key, int limit) {
        StringRedisTemplate template = redis.getIfAvailable();
        if (template != null) {
            try {
                String redisKey = "rl:" + key;
                Long count = template.opsForValue().increment(redisKey);
                if (count != null && count == 1L) {
                    template.expire(redisKey, Duration.ofMinutes(1));
                }
                return count == null || count <= limit;
            } catch (Exception ignored) {
                // fall through to local limiter
            }
        }
        Bucket bucket = buckets.computeIfAbsent(key, k ->
                Bucket.builder()
                        .addLimit(Bandwidth.classic(limit, Refill.greedy(limit, Duration.ofMinutes(1))))
                        .build());
        return bucket.tryConsume(1);
    }
}
