package com.example.moviebooking.ratelimit.filter;

import com.example.moviebooking.common.error.ApiError;
import com.example.moviebooking.common.error.ErrorCode;
import com.example.moviebooking.ratelimit.limiter.RateLimitResult;
import com.example.moviebooking.ratelimit.limiter.RateLimiter;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Gateway-style enforcement middleware for {@code /api/demo/**}: every request
 * spends from its caller's budget before the handler runs. The caller identity
 * is the {@code X-API-Key} header when present, otherwise the client IP.
 *
 * <p>Because a servlet filter runs before Spring MVC, the shared
 * {@code @RestControllerAdvice} cannot translate an exception thrown here, so on
 * a throttle this writes the standard {@link ApiError} body and the
 * {@code X-RateLimit-*}/{@code Retry-After} headers directly.
 */
@Component
@ConditionalOnProperty(name = "ratelimit.filter.enabled", havingValue = "true", matchIfMissing = true)
public class RateLimitFilter extends OncePerRequestFilter {

    private static final String PROTECTED_PREFIX = "/api/demo/";

    private final RateLimiter rateLimiter;
    private final ObjectMapper objectMapper;

    public RateLimitFilter(RateLimiter rateLimiter, ObjectMapper objectMapper) {
        this.rateLimiter = rateLimiter;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(PROTECTED_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String key = clientKey(request);
        RateLimitResult result = rateLimiter.tryAcquire(key);

        response.addHeader("X-RateLimit-Limit", Long.toString(result.limit()));
        response.addHeader("X-RateLimit-Remaining", Long.toString(result.remaining()));

        if (result.allowed()) {
            chain.doFilter(request, response);
            return;
        }

        long retryAfterSeconds = Math.max(1, (long) Math.ceil(result.retryAfter().toMillis() / 1000.0));
        response.addHeader(HttpHeaders.RETRY_AFTER, Long.toString(retryAfterSeconds));
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ApiError body = ApiError.of(HttpStatus.TOO_MANY_REQUESTS.value(), ErrorCode.RATE_LIMITED,
                "Rate limit exceeded for '" + key + "'; retry after " + retryAfterSeconds + "s",
                request.getRequestURI());
        objectMapper.writeValue(response.getWriter(), body);
    }

    private String clientKey(HttpServletRequest request) {
        String apiKey = request.getHeader("X-API-Key");
        if (apiKey != null && !apiKey.isBlank()) {
            return "api-key:" + apiKey;
        }
        return "ip:" + request.getRemoteAddr();
    }
}
