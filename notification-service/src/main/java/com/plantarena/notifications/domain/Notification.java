package com.plantarena.notifications.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class Notification {

    private final UUID id;
    private final UUID userId;
    private final NotificationType type;
    private final String title;
    private final String message;
    private final UUID referenceId;
    private final String referenceType;
    private final UUID eventId;
    private final Instant createdAt;
    private boolean read;
    private Instant readAt;

    public Notification(UUID id, UUID userId, NotificationType type, String title, String message,
                        UUID referenceId, String referenceType, UUID eventId,
                        boolean read, Instant createdAt, Instant readAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.userId = Objects.requireNonNull(userId, "userId");
        this.type = Objects.requireNonNull(type, "type");
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("title не может быть пустым");
        }
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("message не может быть пустым");
        }
        this.title = title;
        this.message = message;
        this.referenceId = referenceId;
        this.referenceType = referenceType;
        this.eventId = eventId;
        this.read = read;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.readAt = readAt;
    }

    public static Notification create(UUID userId, NotificationType type, String title, String message,
                                      UUID referenceId, String referenceType, UUID eventId, Instant now) {
        return new Notification(UUID.randomUUID(), userId, type, title, message,
            referenceId, referenceType, eventId, false, now, null);
    }

    public boolean markRead(Instant now) {
        if (read) {
            return false;
        }
        this.read = true;
        this.readAt = Objects.requireNonNull(now, "now");
        return true;
    }

    public UUID id() {
        return id;
    }

    public UUID userId() {
        return userId;
    }

    public NotificationType type() {
        return type;
    }

    public String title() {
        return title;
    }

    public String message() {
        return message;
    }

    public UUID referenceId() {
        return referenceId;
    }

    public String referenceType() {
        return referenceType;
    }

    public UUID eventId() {
        return eventId;
    }

    public boolean read() {
        return read;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant readAt() {
        return readAt;
    }
}
