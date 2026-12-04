package com.example.resource_service.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.example.resource_service.security.ServiceTokenProvider;
import com.example.resource_service.security.StorageAuthInterceptor;
import com.example.resource_service.tracing.TraceIdClientInterceptor;
import org.springframework.web.client.RestTemplate;

@Configuration
public class AppConfig {

    @Bean
    @LoadBalanced
    public RestTemplate restTemplate(ServiceTokenProvider tokenProvider) {
        RestTemplate restTemplate = new RestTemplate();
        restTemplate.getInterceptors().add(new TraceIdClientInterceptor());
        restTemplate.getInterceptors().add(new StorageAuthInterceptor(tokenProvider));
        return restTemplate;
    }
}
