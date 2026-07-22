package com.example.moviebooking.booking.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "downstream")
public class DownstreamProperties {

    private String movieServiceUrl = "http://localhost:8081";
    private String seatServiceUrl = "http://localhost:8082";
    private String paymentServiceUrl = "http://localhost:8084";
    private Duration connectTimeout = Duration.ofSeconds(2);
    private Duration readTimeout = Duration.ofSeconds(3);

    public String getMovieServiceUrl() {
        return movieServiceUrl;
    }

    public void setMovieServiceUrl(String movieServiceUrl) {
        this.movieServiceUrl = movieServiceUrl;
    }

    public String getSeatServiceUrl() {
        return seatServiceUrl;
    }

    public void setSeatServiceUrl(String seatServiceUrl) {
        this.seatServiceUrl = seatServiceUrl;
    }

    public String getPaymentServiceUrl() {
        return paymentServiceUrl;
    }

    public void setPaymentServiceUrl(String paymentServiceUrl) {
        this.paymentServiceUrl = paymentServiceUrl;
    }

    public Duration getConnectTimeout() {
        return connectTimeout;
    }

    public void setConnectTimeout(Duration connectTimeout) {
        this.connectTimeout = connectTimeout;
    }

    public Duration getReadTimeout() {
        return readTimeout;
    }

    public void setReadTimeout(Duration readTimeout) {
        this.readTimeout = readTimeout;
    }
}
