package com.example.resourceprocessor.tracing;

import org.springframework.amqp.core.MessagePostProcessor;

/** Carries the trace ID inside AMQP messages so the consumer can restore it. */
public final class AmqpTraceSupport {

    public static final String AMQP_HEADER = "traceId";

    private AmqpTraceSupport() {
    }

    /** Adds the current trace ID as a message header when sending. */
    public static MessagePostProcessor withCurrentTrace() {
        return message -> {
            String traceId = TraceIds.current();
            if (traceId != null) {
                message.getMessageProperties().setHeader(AMQP_HEADER, traceId);
            }
            return message;
        };
    }
}
