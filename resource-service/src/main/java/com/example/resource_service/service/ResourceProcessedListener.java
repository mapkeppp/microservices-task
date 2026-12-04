package com.example.resource_service.service;

import com.example.resource_service.config.RabbitMQConfig;
import com.example.resource_service.tracing.AmqpTraceSupport;
import com.example.resource_service.tracing.TraceIds;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

/** Receives "file processed" notifications from the Resource Processor. */
@Slf4j
@Component
@RequiredArgsConstructor
public class ResourceProcessedListener {

    private final ResourceService resourceService;

    @RabbitListener(queues = RabbitMQConfig.PROCESSED_QUEUE_NAME)
    public void handleProcessed(Integer resourceId,
                                @Header(name = AmqpTraceSupport.AMQP_HEADER, required = false) String traceId) {
        TraceIds.bind(traceId);
        try {
            log.info("Resource {} processed, moving to PERMANENT storage", resourceId);
            resourceService.markAsPermanent(resourceId);
        } catch (RuntimeException e) {
            log.error("Failed to move resource {} to PERMANENT storage", resourceId, e);
            // do not requeue: a failing message would otherwise loop forever
            throw new AmqpRejectAndDontRequeueException("Failed to process notification for " + resourceId, e);
        } finally {
            TraceIds.clear();
        }
    }
}
