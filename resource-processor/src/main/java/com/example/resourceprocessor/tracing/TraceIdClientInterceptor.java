package com.example.resourceprocessor.tracing;

import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;

/** Propagates the current trace ID to every outgoing HTTP call. */
public class TraceIdClientInterceptor implements ClientHttpRequestInterceptor {

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        String traceId = TraceIds.current();
        if (traceId != null) {
            request.getHeaders().set(TraceIds.HEADER, traceId);
        }
        return execution.execute(request, body);
    }
}
