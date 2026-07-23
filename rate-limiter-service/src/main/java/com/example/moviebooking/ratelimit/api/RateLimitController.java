package com.example.moviebooking.ratelimit.api;

import com.example.moviebooking.ratelimit.api.dto.RateLimitDtos.CheckRequest;
import com.example.moviebooking.ratelimit.api.dto.RateLimitDtos.CheckResponse;
import com.example.moviebooking.ratelimit.limiter.RateLimitResult;
import com.example.moviebooking.ratelimit.limiter.RateLimiter;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Rate limiting exposed as a standalone service. A caller asks whether a key
 * may proceed; the response carries the standard {@code X-RateLimit-*} headers
 * and returns {@code 429 Too Many Requests} (with {@code Retry-After}) when the
 * budget is exhausted, mirroring how a gateway would enforce limits.
 */
@RestController
@RequestMapping("/api/ratelimit")
public class RateLimitController {

    private final RateLimiter rateLimiter;

    public RateLimitController(RateLimiter rateLimiter) {
        this.rateLimiter = rateLimiter;
    }

    @PostMapping("/check")
    public ResponseEntity<CheckResponse> check(@Valid @RequestBody CheckRequest request) {
        RateLimitResult result = rateLimiter.tryAcquire(request.key(), request.permitsOrDefault());
        CheckResponse body = CheckResponse.from(result, rateLimiter.algorithm());

        HttpHeaders headers = new HttpHeaders();
        headers.add("X-RateLimit-Limit", Long.toString(result.limit()));
        headers.add("X-RateLimit-Remaining", Long.toString(result.remaining()));

        if (result.allowed()) {
            return ResponseEntity.ok().headers(headers).body(body);
        }
        long retryAfterSeconds = Math.max(1, (long) Math.ceil(result.retryAfter().toMillis() / 1000.0));
        headers.add(HttpHeaders.RETRY_AFTER, Long.toString(retryAfterSeconds));
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).headers(headers).body(body);
    }
}
