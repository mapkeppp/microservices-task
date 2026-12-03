package com.example.storage_service.config;

import com.example.storage_service.entity.Storage;
import com.example.storage_service.entity.StorageType;
import com.example.storage_service.repository.StorageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

/**
 * On startup: makes sure the two default storages (STAGING and PERMANENT) exist in the database,
 * then creates the bucket of every storage in the S3-compatible store (localstack).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StorageInitializer implements ApplicationRunner {

    private static final int MAX_ATTEMPTS = 20;
    private static final long RETRY_DELAY_MS = 3000;

    private final StorageRepository storageRepository;
    private final S3Client s3Client;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedIfMissing(StorageType.STAGING, "staging-bucket", "/files");
        seedIfMissing(StorageType.PERMANENT, "permanent-bucket", "/files");

        for (Storage storage : storageRepository.findAll()) {
            ensureBucket(storage.getBucket());
        }
    }

    private void seedIfMissing(StorageType type, String bucket, String path) {
        if (!storageRepository.existsByStorageType(type)) {
            Storage storage = new Storage();
            storage.setStorageType(type);
            storage.setBucket(bucket);
            storage.setPath(path);
            storageRepository.save(storage);
            log.info("Created default storage {} -> {}{}", type, bucket, path);
        }
    }

    private void ensureBucket(String bucket) {
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                try {
                    s3Client.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
                } catch (S3Exception e) {
                    if (e.statusCode() != 404) {
                        throw e;
                    }
                    s3Client.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
                    log.info("Created bucket {}", bucket);
                }
                return;
            } catch (SdkException e) {
                log.warn("Bucket {} not ready (attempt {}/{}): {}", bucket, attempt, MAX_ATTEMPTS, e.getMessage());
                sleep();
            }
        }
        log.error("Bucket {} could not be created; storage operations for it will fail", bucket);
    }

    private void sleep() {
        try {
            Thread.sleep(RETRY_DELAY_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
