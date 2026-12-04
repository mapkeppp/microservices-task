package com.example.resource_service.tracing;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.slf4j.MDC;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TraceIdTest {

    @AfterEach
    void cleanUp() {
        TraceIds.clear();
    }

    @Test
    void keepsWellFormedIncomingId() {
        assertEquals("abc-123", TraceIds.resolve("abc-123"));
    }

    @Test
    void replacesMissingOrUnsafeId() {
        assertNotNull(TraceIds.resolve(null));
        assertTrue(TraceIds.resolve(null).matches("^[A-Za-z0-9-]{1,64}$"));
        assertTrue(TraceIds.resolve("bad id;drop").matches("^[A-Za-z0-9-]{1,64}$"));
        assertNotEquals("bad id;drop", TraceIds.resolve("bad id;drop"));
    }

    @Test
    void filterBindsIdForChainAndEchoesItInResponse() throws Exception {
        TraceIdFilter filter = new TraceIdFilter();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/resources/1");
        request.addHeader(TraceIds.HEADER, "req-42");
        MockHttpServletResponse response = new MockHttpServletResponse();
        final String[] seenInChain = new String[1];
        MockFilterChain chain = new MockFilterChain() {
            @Override
            public void doFilter(jakarta.servlet.ServletRequest req, jakarta.servlet.ServletResponse res) {
                seenInChain[0] = MDC.get(TraceIds.MDC_KEY);
            }
        };

        filter.doFilter(request, response, chain);

        assertEquals("req-42", seenInChain[0]);
        assertEquals("req-42", response.getHeader(TraceIds.HEADER));
        assertNull(MDC.get(TraceIds.MDC_KEY), "MDC must be cleared after the request");
    }

    @Test
    void clientInterceptorAddsCurrentTraceToOutgoingRequest() throws Exception {
        TraceIds.bind("out-7");
        MockClientHttpRequest request = new MockClientHttpRequest(HttpMethod.GET, URI.create("http://song-service/songs"));
        ClientHttpRequestExecution execution = mock(ClientHttpRequestExecution.class);
        ClientHttpResponse response = mock(ClientHttpResponse.class);
        when(execution.execute(any(), eq(new byte[0]))).thenReturn(response);

        new TraceIdClientInterceptor().intercept(request, new byte[0], execution);

        assertEquals("out-7", request.getHeaders().getFirst(TraceIds.HEADER));
    }

    @Test
    void clientInterceptorLeavesHeaderAloneWithoutTrace() throws Exception {
        MockClientHttpRequest request = new MockClientHttpRequest(HttpMethod.GET, URI.create("http://song-service/songs"));
        ClientHttpRequestExecution execution = mock(ClientHttpRequestExecution.class);
        when(execution.execute(any(), eq(new byte[0]))).thenReturn(mock(ClientHttpResponse.class));

        new TraceIdClientInterceptor().intercept(request, new byte[0], execution);

        assertNull(request.getHeaders().getFirst(TraceIds.HEADER));
    }

    private static void assertNotEquals(Object unexpected, Object actual) {
        org.junit.jupiter.api.Assertions.assertNotEquals(unexpected, actual);
    }
}
