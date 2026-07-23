package com.example.moviebooking.ratelimit;

import com.example.moviebooking.ratelimit.config.RateLimitProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication(scanBasePackages = "com.example.moviebooking")
@EnableConfigurationProperties(RateLimitProperties.class)
public class RateLimiterServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(RateLimiterServiceApplication.class, args);
    }
}
