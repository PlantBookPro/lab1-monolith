package com.plantarena.files.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class StoredFile {

    private final UUID id;
    private final UUID ownerId;
    private final String storageKey;
    private final String originalFilename;
    private final String contentType;
    private final long byteSize;
    private final String sha256;
    private final Instant createdAt;

    public StoredFile(UUID id, UUID ownerId, String storageKey, String originalFilename,
                      String contentType, long byteSize, String sha256, Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.ownerId = Objects.requireNonNull(ownerId, "ownerId");
        this.storageKey = requireNonBlank(storageKey, "storageKey");
        this.originalFilename = requireNonBlank(originalFilename, "originalFilename");
        this.contentType = requireNonBlank(contentType, "contentType");
        if (byteSize <= 0) {
            throw new IllegalArgumentException("byteSize должен быть положительным");
        }
        this.byteSize = byteSize;
        this.sha256 = requireNonBlank(sha256, "sha256");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public static StoredFile create(UUID ownerId, String storageKey, String originalFilename,
                                    String contentType, long byteSize, String sha256, Instant now) {
        return new StoredFile(UUID.randomUUID(), ownerId, storageKey, originalFilename,
            contentType, byteSize, sha256, now);
    }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " не может быть пустым");
        }
        return value;
    }

    public UUID id() {
        return id;
    }

    public UUID ownerId() {
        return ownerId;
    }

    public String storageKey() {
        return storageKey;
    }

    public String originalFilename() {
        return originalFilename;
    }

    public String contentType() {
        return contentType;
    }

    public long byteSize() {
        return byteSize;
    }

    public String sha256() {
        return sha256;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
