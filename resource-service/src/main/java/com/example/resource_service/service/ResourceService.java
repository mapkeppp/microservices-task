package com.example.resource_service.service;

import com.example.resource_service.client.StorageClient;
import com.example.resource_service.config.RabbitMQConfig;
import com.example.resource_service.dto.StorageDto;
import com.example.resource_service.entity.Resource;
import com.example.resource_service.exception.ResourceNotFoundException;
import com.example.resource_service.model.FileState;
import com.example.resource_service.model.StorageType;
import com.example.resource_service.repository.ResourceRepository;
import com.example.resource_service.tracing.AmqpTraceSupport;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CopyObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResourceService {

    private final ResourceRepository resourceRepository;
    private final RestTemplate restTemplate;
    private final S3Client s3Client;
    private final RabbitTemplate rabbitTemplate;
    private final StorageClient storageClient;

    @Value("${song.service.url:http://song-service/songs}")
    private String songServiceUrl;

    /**
     * Stores a new file in STAGING storage, records its state and location,
     * and only then sends it to the Resource Processor.
     * Not @Transactional on purpose: the row must be committed before the message is sent,
     * otherwise the processor could receive an id it cannot find yet.
     */
    public Integer uploadResource(byte[] audioData) {
        StorageDto staging = storageClient.getStorageByType(StorageType.STAGING);
        String s3Key = objectKey(staging.path(), UUID.randomUUID() + ".mp3");

        s3Client.putObject(
                PutObjectRequest.builder().bucket(staging.bucket()).key(s3Key).build(),
                RequestBody.fromBytes(audioData));

        Resource resource = new Resource();
        resource.setS3Key(s3Key);
        resource.setBucket(staging.bucket());
        resource.setPath(staging.path());
        resource.setState(FileState.STAGING);
        resource = resourceRepository.save(resource);

        rabbitTemplate.convertAndSend(RabbitMQConfig.QUEUE_NAME, resource.getId(),
                AmqpTraceSupport.withCurrentTrace());
        return resource.getId();
    }

    public byte[] getResourceById(Integer id) {
        if (id <= 0) {
            throw new IllegalArgumentException(
                    "Invalid value '" + id + "' for ID. Must be a positive integer"
            );
        }

        Resource resource = resourceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Resource with ID=" + id + " not found"));

        try {
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(resource.getBucket())
                    .key(resource.getS3Key())
                    .build();
            return s3Client.getObjectAsBytes(getObjectRequest).asByteArray();
        } catch (Exception e) {
            throw new ResourceNotFoundException("File not found in Cloud Storage for ID=" + id);
        }
    }

    /**
     * Moves a successfully processed file from its current location to PERMANENT storage
     * and updates its state and location in the database. Repeated notifications are ignored.
     */
    @Transactional
    public void markAsPermanent(Integer resourceId) {
        Resource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new ResourceNotFoundException("Resource with ID=" + resourceId + " not found"));

        if (resource.getState() == FileState.PERMANENT) {
            log.info("Resource {} is already PERMANENT, nothing to do", resourceId);
            return;
        }

        StorageDto permanent = storageClient.getStorageByType(StorageType.PERMANENT);
        String oldBucket = resource.getBucket();
        String oldKey = resource.getS3Key();
        String fileName = oldKey.substring(oldKey.lastIndexOf('/') + 1);
        String newKey = objectKey(permanent.path(), fileName);

        s3Client.copyObject(CopyObjectRequest.builder()
                .sourceBucket(oldBucket)
                .sourceKey(oldKey)
                .destinationBucket(permanent.bucket())
                .destinationKey(newKey)
                .build());

        resource.setState(FileState.PERMANENT);
        resource.setBucket(permanent.bucket());
        resource.setPath(permanent.path());
        resource.setS3Key(newKey);
        resourceRepository.save(resource);

        try {
            s3Client.deleteObject(DeleteObjectRequest.builder().bucket(oldBucket).key(oldKey).build());
        } catch (Exception e) {
            log.warn("Copied resource {} to PERMANENT, but failed to delete old object {}/{}",
                    resourceId, oldBucket, oldKey, e);
        }
    }

    public List<Integer> deleteResources(String csvIds) {
        if (csvIds != null && csvIds.length() > 200) {
            throw new IllegalArgumentException(
                    "CSV string is too long: received " + csvIds.length() + " characters, maximum allowed is 200"
            );
        }

        List<Integer> ids = new ArrayList<>();
        if (csvIds != null && !csvIds.isEmpty()) {
            for (String idStr : csvIds.split(",")) {
                idStr = idStr.trim();
                try {
                    int id = Integer.parseInt(idStr);
                    if (id <= 0) {
                        throw new IllegalArgumentException("Invalid ID format: '" + idStr + "'. Only positive integers are allowed");
                    }
                    ids.add(id);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Invalid ID format: '" + idStr + "'. Only positive integers are allowed");
                }
            }
        }

        List<Resource> found = new ArrayList<>();
        for (Integer id : ids.stream().distinct().collect(Collectors.toList())) {
            resourceRepository.findById(id).ifPresent(found::add);
        }

        if (found.isEmpty()) {
            return new ArrayList<>();
        }

        // 1. Remove files from storage and records from the database first,
        //    so a failure in song-service cannot leave orphaned files or rows behind.
        List<Integer> deletedIds = new ArrayList<>();
        for (Resource resource : found) {
            try {
                DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
                        .bucket(resource.getBucket())
                        .key(resource.getS3Key())
                        .build();
                s3Client.deleteObject(deleteObjectRequest);
            } catch (Exception e) {
                log.warn("Failed to delete S3 object {} for resource {}", resource.getS3Key(), resource.getId(), e);
            }
            resourceRepository.deleteById(resource.getId());
            deletedIds.add(resource.getId());
        }

        // 2. Only at the very end, ask song-service to delete the matching songs.
        //    If the songs are already gone (404), that is not an error.
        String csv = found.stream()
                .map(resource -> String.valueOf(resource.getId()))
                .collect(Collectors.joining(","));
        try {
            restTemplate.delete(songServiceUrl + "?id=" + csv);
        } catch (HttpClientErrorException.NotFound e) {
            log.info("Songs for resources [{}] were already deleted", csv);
        } catch (RestClientException e) {
            // Files and rows are already removed; a song-service outage must not turn this into a 500.
            // The songs for these ids remain in song-service and need a manual or scheduled cleanup.
            log.error("Resources [{}] deleted, but song-service did not delete their songs: {}", csv, e.getMessage());
        }

        return deletedIds;
    }

    /** Builds an object key from a storage path ("/files") and a file name. */
    static String objectKey(String path, String fileName) {
        String prefix = path == null ? "" : path.replaceAll("^/+", "").replaceAll("/+$", "");
        return prefix.isEmpty() ? fileName : prefix + "/" + fileName;
    }
}
