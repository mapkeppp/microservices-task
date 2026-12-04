package com.example.resource_service.entity;

import com.example.resource_service.model.StorageType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Stub copy of a storage entry, used when the Storage Service is unavailable (circuit breaker fallback). */
@Entity
@Table(name = "storage_stubs")
@Getter
@Setter
@NoArgsConstructor
public class StorageStub {

    @Id
    private Integer id;

    @Enumerated(EnumType.STRING)
    @Column(name = "storage_type", nullable = false, unique = true, length = 20)
    private StorageType storageType;

    @Column(name = "bucket", nullable = false, length = 255)
    private String bucket;

    @Column(name = "path", nullable = false, length = 255)
    private String path;
}
