package com.example.resourceprocessor.service;

import com.example.resourceprocessor.config.RabbitMQConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ResourceProcessingListener {

    private final ResourceProcessingService processingService;
    private final RabbitTemplate rabbitTemplate;

    @RabbitListener(queues = RabbitMQConfig.QUEUE_NAME)
    public void handleMessage(Integer resourceId) {
        log.info("Received message for resourceId: {}", resourceId);
        processingService.processResource(resourceId);

        // notify resource-service asynchronously that the file was processed successfully
        rabbitTemplate.convertAndSend(RabbitMQConfig.PROCESSED_QUEUE_NAME, resourceId);
        log.info("Notified resource-service that resourceId {} is processed", resourceId);
    }
}
