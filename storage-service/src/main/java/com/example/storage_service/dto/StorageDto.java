package com.example.storage_service.dto;

import com.example.storage_service.entity.StorageType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Request body for POST /storages. */
public record StorageDto(
        @NotNull(message = "Storage type is required")
        StorageType storageType,

        @NotBlank(message = "Bucket is required")
        @Size(max = 255, message = "Bucket must be at most 255 characters")
        String bucket,

        @NotBlank(message = "Path is required")
        @Size(max = 255, message = "Path must be at most 255 characters")
        String path
) {
}
