package com.snappaste.config;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private final Map<String, Bucket> createBuckets = new ConcurrentHashMap<>();
    private final Map<String, Bucket> unlockBuckets = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();
        String method = request.getMethod();
        String clientIp = extractClientIp(request);

        if ("POST".equalsIgnoreCase(method) && "/api/pastes".equals(path)) {
            Bucket bucket = createBuckets.computeIfAbsent(clientIp, k -> createNewBucket(10, Duration.ofMinutes(1)));
            if (!bucket.tryConsume(1)) {
                sendRateLimitResponse(response, "Rate limit exceeded: max 10 pastes per minute.");
                return;
            }
        } else if ("POST".equalsIgnoreCase(method) && path.matches("^/api/pastes/[^/]+/unlock$")) {
            Bucket bucket = unlockBuckets.computeIfAbsent(clientIp, k -> createNewBucket(15, Duration.ofMinutes(1)));
            if (!bucket.tryConsume(1)) {
                sendRateLimitResponse(response, "Too many unlock attempts. Please wait 1 minute.");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private Bucket createNewBucket(int capacity, Duration refillDuration) {
        Bandwidth limit = Bandwidth.builder()
                .capacity(capacity)
                .refillGreedy(capacity, refillDuration)
                .build();
        return Bucket.builder().addLimit(limit).build();
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private void sendRateLimitResponse(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"error\":\"" + message + "\"}");
    }
}
