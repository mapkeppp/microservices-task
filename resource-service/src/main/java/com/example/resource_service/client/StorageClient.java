package com.example.resource_service.client;

import com.example.resource_service.dto.StorageDto;
import com.example.resource_service.entity.StorageStub;
import com.example.resource_service.model.StorageType;
import com.example.resource_service.repository.StorageStubRepository;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;

/**
 * Calls the Storage Service through a circuit breaker.
 * If the Storage Service is unavailable (or the breaker is open), returns the stub data stored in this service.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StorageClient {

    private final RestTemplate restTemplate;
    private final StorageStubRepository stubRepository;
    private final CircuitBreaker storageCircuitBreaker;

    @Value("${storage.service.url:http://storage-service}")
    private String storageServiceUrl;

    public StorageDto getStorageByType(StorageType type) {
        try {
            return storageCircuitBreaker.executeSupplier(() -> fetchFromStorageService(type));
        } catch (RuntimeException e) {
            log.warn("Storage Service unavailable for {} ({}); using stub data", type, e.getMessage());
            return stubFor(type);
        }
    }

    private StorageDto fetchFromStorageService(StorageType type) {
        StorageDto[] storages = restTemplate.getForObject(storageServiceUrl + "/storages", StorageDto[].class);
        if (storages == null) {
            throw new IllegalStateException("Empty response from Storage Service");
        }
        return Arrays.stream(storages)
                .filter(s -> s.storageType() == type)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No storage of type " + type));
    }

    private StorageDto stubFor(StorageType type) {
        return stubRepository.findByStorageType(type)
                .map(StorageClient::toDto)
                .orElseThrow(() -> new IllegalStateException("No stub data for storage type " + type));
    }

    private static StorageDto toDto(StorageStub stub) {
        return new StorageDto(stub.getId(), stub.getStorageType(), stub.getBucket(), stub.getPath());
    }
}
