package com.example.moviebooking.booking.client;

import com.example.moviebooking.common.error.ApiError;
import com.example.moviebooking.common.exception.UpstreamServiceException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.util.function.Supplier;

/**
 * Base class for downstream HTTP clients. Centralizes two error-handling
 * concerns so no subclass can accidentally swallow a failure:
 * <ul>
 *   <li>HTTP error responses are parsed into an {@link ApiError} and rethrown
 *       as the matching local exception via {@link DownstreamErrorTranslator}.</li>
 *   <li>Transport failures (connect/read timeouts, connection refused) are
 *       wrapped in {@link UpstreamServiceException} with the cause preserved,
 *       so they read as retryable 503s rather than leaking as raw 500s.</li>
 * </ul>
 */
abstract class AbstractDownstreamClient {

    private static final Logger log = LoggerFactory.getLogger(AbstractDownstreamClient.class);

    protected final RestClient client;
    protected final String serviceName;
    private final ObjectMapper objectMapper;

    protected AbstractDownstreamClient(RestClient restClient, String serviceName,
                                       ObjectMapper objectMapper) {
        this.serviceName = serviceName;
        this.objectMapper = objectMapper;
        this.client = restClient.mutate()
                .defaultStatusHandler(org.springframework.http.HttpStatusCode::isError, this::handleError)
                .build();
    }

    private void handleError(org.springframework.http.HttpRequest request, ClientHttpResponse response)
            throws IOException {
        ApiError body = parseBody(response);
        throw DownstreamErrorTranslator.translate(serviceName, response.getStatusCode(), body);
    }

    private ApiError parseBody(ClientHttpResponse response) {
        try (var in = response.getBody()) {
            byte[] bytes = in.readAllBytes();
            if (bytes.length == 0) {
                return null;
            }
            return objectMapper.readValue(bytes, ApiError.class);
        } catch (IOException e) {
            // Malformed/empty error body must not mask the fact that the call
            // failed; fall back to a status-only translation.
            log.warn("Could not parse error body from {}: {}", serviceName, e.getMessage());
            return null;
        }
    }

    protected <T> T execute(Supplier<T> call) {
        try {
            return call.get();
        } catch (ResourceAccessException e) {
            throw new UpstreamServiceException(serviceName, e.getMessage(), e);
        }
    }
}
