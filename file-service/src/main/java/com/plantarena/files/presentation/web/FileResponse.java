package com.plantarena.files.presentation.web;

import com.plantarena.files.application.dto.FileResult;
import java.time.Instant;
import java.util.UUID;

public record FileResponse(
    UUID id,
    UUID ownerId,
    String originalFilename,
    String contentType,
    long byteSize,
    String sha256,
    Instant createdAt
) {
    public static FileResponse from(FileResult result) {
        return new FileResponse(
            result.id(),
            result.ownerId(),
            result.originalFilename(),
            result.contentType(),
            result.byteSize(),
            result.sha256(),
            result.createdAt());
    }
}
