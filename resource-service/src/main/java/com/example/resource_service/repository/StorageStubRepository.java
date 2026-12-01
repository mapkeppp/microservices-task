package com.example.resource_service.repository;

import com.example.resource_service.entity.StorageStub;
import com.example.resource_service.model.StorageType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface StorageStubRepository extends JpaRepository<StorageStub, Integer> {

    Optional<StorageStub> findByStorageType(StorageType storageType);
}
