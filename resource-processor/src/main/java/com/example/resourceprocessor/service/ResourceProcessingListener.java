package com.example.resourceprocessor.service;

import com.example.resourceprocessor.config.RabbitMQConfig;
import com.example.resourceprocessor.tracing.AmqpTraceSupport;
import com.example.resourceprocessor.tracing.TraceIds;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ResourceProcessingListener {

    private final ResourceProcessingService processingService;
    private final RabbitTemplate rabbitTemplate;

    @RabbitListener(queues = RabbitMQConfig.QUEUE_NAME)
    public void handleMessage(Integer resourceId,
                              @Header(name = AmqpTraceSupport.AMQP_HEADER, required = false) String traceId) {
        TraceIds.bind(traceId);
        try {
            log.info("Received message for resourceId: {}", resourceId);
            processingService.processResource(resourceId);

            // notify resource-service asynchronously that the file was processed successfully
            rabbitTemplate.convertAndSend(RabbitMQConfig.PROCESSED_QUEUE_NAME, resourceId,
                    AmqpTraceSupport.withCurrentTrace());
            log.info("Notified resource-service that resourceId {} is processed", resourceId);
        } finally {
            TraceIds.clear();
        }
    }
}
