package com.plantarena.files.application.dto;

import com.plantarena.files.domain.StoredFile;
import java.time.Instant;
import java.util.UUID;

public record FileResult(
    UUID id,
    UUID ownerId,
    String originalFilename,
    String contentType,
    long byteSize,
    String sha256,
    Instant createdAt
) {
    public static FileResult from(StoredFile file) {
        return new FileResult(
            file.id(),
            file.ownerId(),
            file.originalFilename(),
            file.contentType(),
            file.byteSize(),
            file.sha256(),
            file.createdAt());
    }
}
