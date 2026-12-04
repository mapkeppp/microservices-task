package com.example.resource_service.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/**
 * Obtains a service-to-service access token from Keycloak (OAuth2 client_credentials)
 * and caches it until shortly before it expires.
 */
@Slf4j
@Component
public class ServiceTokenProvider {

    private static final Duration REFRESH_MARGIN = Duration.ofSeconds(30);

    // plain RestTemplate: Keycloak is not registered in Eureka, so no load balancing here
    private final RestTemplate tokenRestTemplate = new RestTemplate();

    private final String tokenUri;
    private final String clientId;
    private final String clientSecret;

    private String cachedToken;
    private Instant expiresAt = Instant.EPOCH;

    public ServiceTokenProvider(@Value("${keycloak.token-uri}") String tokenUri,
                                @Value("${keycloak.client-id}") String clientId,
                                @Value("${keycloak.client-secret}") String clientSecret) {
        this.tokenUri = tokenUri;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    public synchronized String getToken() {
        if (cachedToken == null || Instant.now().isAfter(expiresAt.minus(REFRESH_MARGIN))) {
            requestNewToken();
        }
        return cachedToken;
    }

    private void requestNewToken() {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        @SuppressWarnings("unchecked")
        Map<String, Object> response = tokenRestTemplate.postForObject(
                tokenUri, new org.springframework.http.HttpEntity<>(form, headers), Map.class);
        if (response == null || response.get("access_token") == null) {
            throw new IllegalStateException("Keycloak returned no access token");
        }
        long expiresIn = ((Number) response.getOrDefault("expires_in", 60)).longValue();
        cachedToken = (String) response.get("access_token");
        expiresAt = Instant.now().plusSeconds(expiresIn);
        log.debug("Obtained service token for client {}, valid for {} s", clientId, expiresIn);
    }
}
