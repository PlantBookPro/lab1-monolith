package com.plantarena.files.infrastructure.storage;

import com.plantarena.files.application.gateway.ObjectStorage;
import com.plantarena.files.domain.FileNotFoundException;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.BucketAlreadyExistsException;
import software.amazon.awssdk.services.s3.model.BucketAlreadyOwnedByYouException;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@RequiredArgsConstructor
public class S3ObjectStorage implements ObjectStorage {

    private final S3Client s3Client;
    private final String bucket;
    private final AtomicBoolean bucketReady = new AtomicBoolean(false);

    @Override
    public String save(byte[] content, String extension) {
        ensureBucketExists();
        String safeExt = (extension == null || extension.isBlank())
            ? "bin" : extension.replaceAll("[^A-Za-z0-9]", "");
        if (safeExt.isEmpty()) {
            safeExt = "bin";
        }
        String storageKey = UUID.randomUUID() + "." + safeExt;
        s3Client.putObject(
            PutObjectRequest.builder()
                .bucket(bucket)
                .key(storageKey)
                .build(),
            RequestBody.fromBytes(content));
        return storageKey;
    }

    @Override
    public byte[] read(String storageKey) {
        ensureBucketExists();
        try {
            return s3Client.getObjectAsBytes(
                GetObjectRequest.builder()
                    .bucket(bucket)
                    .key(storageKey)
                    .build())
                .asByteArray();
        } catch (NoSuchKeyException e) {
            throw new FileNotFoundException("Файл не найден в S3-хранилище: " + storageKey);
        }
    }

    @Override
    public void delete(String storageKey) {
        ensureBucketExists();
        s3Client.deleteObject(
            DeleteObjectRequest.builder()
                .bucket(bucket)
                .key(storageKey)
                .build());
    }

    private void ensureBucketExists() {
        if (bucketReady.get()) {
            return;
        }
        synchronized (bucketReady) {
            if (bucketReady.get()) {
                return;
            }
            try {
                s3Client.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
            } catch (NoSuchBucketException missing) {
                try {
                    s3Client.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
                } catch (BucketAlreadyExistsException | BucketAlreadyOwnedByYouException ignored) {
                    // Бакет уже создан параллельно
                }
            }
            bucketReady.set(true);
        }
    }
}
