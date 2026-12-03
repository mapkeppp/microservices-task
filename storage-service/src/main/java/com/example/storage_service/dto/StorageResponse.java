package com.example.storage_service.dto;

import com.example.storage_service.entity.StorageType;

/** Storage entry as returned by GET /storages. */
public record StorageResponse(Integer id, StorageType storageType, String bucket, String path) {
}
