package com.example.apigateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

    @Value("${grafana.url:http://grafana:3000}")
    private String grafanaUrl;

    @Bean
    public RouteLocator routes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("song-service", r -> r
                        .path("/songs", "/songs/**")
                        .uri("lb://song-service"))
                .route("resource-service", r -> r
                        .path("/resources", "/resources/**")
                        .uri("lb://resource-service"))
                // storage types: JWT is checked by storage-service itself, the gateway forwards the Authorization header
                .route("storage-service", r -> r
                        .path("/storages", "/storages/**")
                        .uri("lb://storage-service"))
                // visualization tool, reachable through the gateway at /grafana
                .route("grafana", r -> r
                        .path("/grafana", "/grafana/**")
                        .uri(grafanaUrl))
                .build();
    }
}
