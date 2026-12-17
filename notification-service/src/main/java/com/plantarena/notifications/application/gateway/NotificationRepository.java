package com.plantarena.notifications.application.gateway;

import com.plantarena.notifications.domain.Notification;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository {

    Notification save(Notification notification);

    Optional<Notification> findById(UUID id);

    List<Notification> findByUser(UUID userId, boolean unreadOnly, int offset, int limit);

    long countByUser(UUID userId, boolean unreadOnly);

    int markAllRead(UUID userId, Instant readAt);
}
