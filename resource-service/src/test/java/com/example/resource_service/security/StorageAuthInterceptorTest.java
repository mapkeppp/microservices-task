package com.example.resource_service.security;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpResponse;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StorageAuthInterceptorTest {

    private final ServiceTokenProvider tokenProvider = mock(ServiceTokenProvider.class);
    private final StorageAuthInterceptor interceptor = new StorageAuthInterceptor(tokenProvider);

    @Test
    void addsBearerTokenForStorageCalls() throws Exception {
        when(tokenProvider.getToken()).thenReturn("token-123");
        HttpRequest request = request("http://storage-service/storages");
        ClientHttpRequestExecution execution = mock(ClientHttpRequestExecution.class);
        ClientHttpResponse response = mock(ClientHttpResponse.class);
        when(execution.execute(any(), any())).thenReturn(response);

        interceptor.intercept(request, new byte[0], execution);

        assertEquals("Bearer token-123", request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION));
        verify(execution).execute(eq(request), any());
    }

    @Test
    void leavesOtherCallsUntouched() throws Exception {
        HttpRequest request = request("http://song-service/songs");
        ClientHttpRequestExecution execution = mock(ClientHttpRequestExecution.class);

        interceptor.intercept(request, new byte[0], execution);

        assertNull(request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION));
    }

    private static HttpRequest request(String uri) {
        HttpRequest request = mock(HttpRequest.class);
        when(request.getURI()).thenReturn(URI.create(uri));
        when(request.getMethod()).thenReturn(HttpMethod.GET);
        when(request.getHeaders()).thenReturn(new HttpHeaders());
        return request;
    }
}
