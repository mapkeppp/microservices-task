package com.example.resource_service.client;

import com.example.resource_service.dto.StorageDto;
import com.example.resource_service.entity.StorageStub;
import com.example.resource_service.model.StorageType;
import com.example.resource_service.repository.StorageStubRepository;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StorageClientTest {

    @Mock
    private RestTemplate restTemplate;

    @Mock
    private StorageStubRepository stubRepository;

    private StorageClient client;

    @BeforeEach
    void setUp() {
        CircuitBreaker breaker = CircuitBreakerRegistry.of(
                CircuitBreakerConfig.custom().slidingWindowSize(5).minimumNumberOfCalls(5).build()
        ).circuitBreaker("test");
        client = new StorageClient(restTemplate, stubRepository, breaker);
    }

    @Test
    void returnsStorageFromServiceWhenAvailable() {
        StorageDto[] response = {
                new StorageDto(1, StorageType.STAGING, "staging-bucket", "/files"),
                new StorageDto(2, StorageType.PERMANENT, "permanent-bucket", "/files")
        };
        when(restTemplate.getForObject(anyString(), eq(StorageDto[].class))).thenReturn(response);

        StorageDto result = client.getStorageByType(StorageType.PERMANENT);

        assertEquals("permanent-bucket", result.bucket());
        assertEquals(2, result.id());
    }

    @Test
    void fallsBackToStubWhenStorageServiceIsDown() {
        when(restTemplate.getForObject(anyString(), eq(StorageDto[].class)))
                .thenThrow(new ResourceAccessException("Connection refused"));
        StorageStub stub = new StorageStub();
        stub.setId(1);
        stub.setStorageType(StorageType.STAGING);
        stub.setBucket("staging-bucket");
        stub.setPath("/files");
        when(stubRepository.findByStorageType(StorageType.STAGING)).thenReturn(Optional.of(stub));

        StorageDto result = client.getStorageByType(StorageType.STAGING);

        assertEquals(StorageType.STAGING, result.storageType());
        assertEquals("staging-bucket", result.bucket());
        assertEquals("/files", result.path());
    }
}
