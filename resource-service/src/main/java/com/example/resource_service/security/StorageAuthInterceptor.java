package com.example.resource_service.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;

/**
 * Adds "Authorization: Bearer" with the service token to calls made to storage-service.
 * If a token cannot be obtained, the request goes out without it and storage-service answers 401;
 * the caller then falls back to stub data through the circuit breaker.
 */
@Slf4j
@RequiredArgsConstructor
public class StorageAuthInterceptor implements ClientHttpRequestInterceptor {

    private final ServiceTokenProvider tokenProvider;

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        String path = request.getURI().getPath();
        if (path != null && path.startsWith("/storages")) {
            try {
                request.getHeaders().setBearerAuth(tokenProvider.getToken());
            } catch (RuntimeException e) {
                log.warn("Could not obtain service token for storage-service: {}", e.getMessage());
            }
        }
        return execution.execute(request, body);
    }
}
