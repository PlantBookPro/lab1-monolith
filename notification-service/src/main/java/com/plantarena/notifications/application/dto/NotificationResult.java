package com.plantarena.notifications.application.dto;

import com.plantarena.notifications.domain.Notification;
import java.time.Instant;
import java.util.UUID;

public record NotificationResult(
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
    public static NotificationResult from(Notification n) {
        return new NotificationResult(
            n.id(),
            n.userId(),
            n.type().name(),
            n.title(),
            n.message(),
            n.referenceId(),
            n.referenceType(),
            n.read(),
            n.createdAt(),
            n.readAt());
    }
}
