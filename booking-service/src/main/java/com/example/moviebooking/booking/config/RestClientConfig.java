package com.example.moviebooking.booking.config;

import org.springframework.boot.web.client.ClientHttpRequestFactories;
import org.springframework.boot.web.client.ClientHttpRequestFactorySettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    private final DownstreamProperties props;

    public RestClientConfig(DownstreamProperties props) {
        this.props = props;
    }

    private ClientHttpRequestFactory requestFactory() {
        ClientHttpRequestFactorySettings settings = ClientHttpRequestFactorySettings.DEFAULTS
                .withConnectTimeout(props.getConnectTimeout())
                .withReadTimeout(props.getReadTimeout());
        return ClientHttpRequestFactories.get(settings);
    }

    @Bean
    public RestClient movieRestClient() {
        return RestClient.builder()
                .baseUrl(props.getMovieServiceUrl())
                .requestFactory(requestFactory())
                .build();
    }

    @Bean
    public RestClient seatRestClient() {
        return RestClient.builder()
                .baseUrl(props.getSeatServiceUrl())
                .requestFactory(requestFactory())
                .build();
    }

    @Bean
    public RestClient paymentRestClient() {
        return RestClient.builder()
                .baseUrl(props.getPaymentServiceUrl())
                .requestFactory(requestFactory())
                .build();
    }
}
