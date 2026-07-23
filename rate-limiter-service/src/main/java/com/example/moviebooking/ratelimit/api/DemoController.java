package com.example.moviebooking.ratelimit.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * A trivial protected endpoint used to demonstrate enforcement via
 * {@link com.example.moviebooking.ratelimit.filter.RateLimitFilter}. Requests
 * to {@code /api/demo/**} are throttled per caller before reaching this handler.
 */
@RestController
public class DemoController {

    @GetMapping("/api/demo/ping")
    public Map<String, Object> ping() {
        return Map.of("pong", true);
    }
}
