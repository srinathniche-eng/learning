package com.example.moviebooking.ratelimit.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Exercises the HTTP surface end to end against the default in-memory limiter:
 * the {@code /check} API and the {@code /api/demo/**} enforcement filter.
 * A capacity of 2 with an effectively-infinite refill period makes the third
 * request deterministically fail.
 */
@SpringBootTest(properties = {
        "ratelimit.backend=memory",
        "ratelimit.algorithm=TOKEN_BUCKET",
        "ratelimit.capacity=2",
        "ratelimit.refill-tokens=1",
        "ratelimit.refill-period=PT1H"
})
@AutoConfigureMockMvc
class RateLimitApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void checkEndpointAllowsThenReturns429WithHeaders() throws Exception {
        String body = "{\"key\":\"user-42\"}";

        mockMvc.perform(post("/api/ratelimit/check").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(header().string("X-RateLimit-Limit", "2"))
                .andExpect(header().string("X-RateLimit-Remaining", "1"))
                .andExpect(jsonPath("$.allowed", is(true)));

        mockMvc.perform(post("/api/ratelimit/check").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(header().string("X-RateLimit-Remaining", "0"));

        mockMvc.perform(post("/api/ratelimit/check").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.allowed", is(false)));
    }

    @Test
    void checkEndpointRejectsBlankKey() throws Exception {
        mockMvc.perform(post("/api/ratelimit/check")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"key\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("VALIDATION_FAILED")));
    }

    @Test
    void demoEndpointIsThrottledByFilter() throws Exception {
        mockMvc.perform(get("/api/demo/ping"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-RateLimit-Limit", "2"));

        mockMvc.perform(get("/api/demo/ping"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/demo/ping"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.code", is("RATE_LIMITED")));
    }
}
