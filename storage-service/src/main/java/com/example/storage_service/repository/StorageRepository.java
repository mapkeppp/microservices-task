package com.example.storage_service.repository;

import com.example.storage_service.entity.Storage;
import com.example.storage_service.entity.StorageType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StorageRepository extends JpaRepository<Storage, Integer> {

    boolean existsByStorageType(StorageType storageType);
}
