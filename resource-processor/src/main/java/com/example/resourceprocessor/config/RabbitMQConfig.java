package com.example.resourceprocessor.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String QUEUE_NAME = "resource-processing-queue";
    public static final String PROCESSED_QUEUE_NAME = "resource-processed-queue";

    @Bean
    public Queue resourceQueue() {
        return new Queue(QUEUE_NAME, true);
    }

    @Bean
    public Queue resourceProcessedQueue() {
        return new Queue(PROCESSED_QUEUE_NAME, true);
    }
}
