package com.example.resourceprocessor.tracing;

import org.slf4j.MDC;

import java.util.UUID;
import java.util.regex.Pattern;

/** Trace ID: one value per request, carried in the X-Trace-Id header and in logs (MDC key "traceId"). */
public final class TraceIds {

    public static final String HEADER = "X-Trace-Id";
    public static final String MDC_KEY = "traceId";

    private static final Pattern VALID = Pattern.compile("^[A-Za-z0-9-]{1,64}$");

    private TraceIds() {
    }

    /** Returns the incoming trace ID if it is well-formed, otherwise a new one. */
    public static String resolve(String incoming) {
        if (incoming != null && VALID.matcher(incoming).matches()) {
            return incoming;
        }
        return UUID.randomUUID().toString().replace("-", "");
    }

    /** Binds the trace ID to MDC for the current thread; pair with clear(). */
    public static String bind(String incoming) {
        String traceId = resolve(incoming);
        MDC.put(MDC_KEY, traceId);
        return traceId;
    }

    public static String current() {
        return MDC.get(MDC_KEY);
    }

    public static void clear() {
        MDC.remove(MDC_KEY);
    }
}
