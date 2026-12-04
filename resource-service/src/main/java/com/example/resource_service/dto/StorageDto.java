package com.example.resource_service.dto;

import com.example.resource_service.model.StorageType;

/** One storage entry; same structure as the Storage Service response (GET /storages). */
public record StorageDto(Integer id, StorageType storageType, String bucket, String path) {
}
