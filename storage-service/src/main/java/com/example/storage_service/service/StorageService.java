package com.example.storage_service.service;

import com.example.storage_service.dto.StorageDto;
import com.example.storage_service.dto.StorageResponse;
import com.example.storage_service.entity.Storage;
import com.example.storage_service.repository.StorageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StorageService {

    private static final int MAX_CSV_LENGTH = 200;

    private final StorageRepository storageRepository;

    @Transactional
    public Integer createStorage(StorageDto dto) {
        if (storageRepository.existsByStorageType(dto.storageType())) {
            throw new IllegalArgumentException("Storage of type " + dto.storageType() + " already exists");
        }
        Storage storage = new Storage();
        storage.setStorageType(dto.storageType());
        storage.setBucket(dto.bucket());
        storage.setPath(dto.path());
        return storageRepository.save(storage).getId();
    }

    @Transactional(readOnly = true)
    public List<StorageResponse> getAllStorages() {
        return storageRepository.findAll().stream()
                .sorted((a, b) -> Integer.compare(a.getId(), b.getId()))
                .map(s -> new StorageResponse(s.getId(), s.getStorageType(), s.getBucket(), s.getPath()))
                .collect(Collectors.toList());
    }

    /**
     * Deletes the given storages. IDs that do not exist are ignored.
     * Returns the IDs that were actually deleted.
     */
    @Transactional
    public List<Integer> deleteStorages(String csvIds) {
        if (csvIds == null || csvIds.isBlank()) {
            throw new IllegalArgumentException("Parameter 'id' must contain at least one storage ID");
        }
        if (csvIds.length() >= MAX_CSV_LENGTH) {
            throw new IllegalArgumentException(
                    "CSV string is too long: received " + csvIds.length()
                            + " characters, maximum allowed is " + (MAX_CSV_LENGTH - 1));
        }

        List<Integer> ids = new ArrayList<>();
        for (String part : csvIds.split(",")) {
            String trimmed = part.trim();
            try {
                int id = Integer.parseInt(trimmed);
                if (id <= 0) {
                    throw new IllegalArgumentException("Invalid ID format: '" + trimmed + "'. Only positive integers are allowed");
                }
                ids.add(id);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Invalid ID format: '" + trimmed + "'. Only positive integers are allowed");
            }
        }

        List<Integer> deleted = new ArrayList<>();
        for (Integer id : ids.stream().distinct().collect(Collectors.toList())) {
            if (storageRepository.existsById(id)) {
                storageRepository.deleteById(id);
                deleted.add(id);
            }
        }
        return deleted;
    }
}
