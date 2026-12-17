package com.plantarena.notifications.adapter.in.web;

import com.plantarena.notifications.application.NotificationResult;
import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
    UUID id,
    UUID userId,
    String type,
    String title,
    String message,
    UUID referenceId,
    String referenceType,
    boolean read,
    Instant createdAt,
    Instant readAt
) {
    public static NotificationResponse from(NotificationResult r) {
        return new NotificationResponse(
            r.id(),
            r.userId(),
            r.type(),
            r.title(),
            r.message(),
            r.referenceId(),
            r.referenceType(),
            r.read(),
            r.createdAt(),
            r.readAt());
    }
}
