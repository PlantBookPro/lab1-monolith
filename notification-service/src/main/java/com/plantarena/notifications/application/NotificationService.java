package com.plantarena.notifications.application;

import com.plantarena.notifications.application.port.in.GetUnreadCountUseCase;
import com.plantarena.notifications.application.port.in.ListNotificationsUseCase;
import com.plantarena.notifications.application.port.in.MarkNotificationReadUseCase;
import com.plantarena.notifications.application.port.in.RecordNotificationUseCase;
import com.plantarena.notifications.domain.Notification;
import com.plantarena.notifications.domain.NotificationNotFoundException;
import com.plantarena.notifications.domain.NotificationRepository;
import com.plantarena.notifications.domain.NotificationType;
import com.plantarena.shared.security.CurrentActor;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationService implements RecordNotificationUseCase, ListNotificationsUseCase,
        MarkNotificationReadUseCase, GetUnreadCountUseCase {

    private final NotificationRepository repository;
    private final NotificationsAccessPolicy accessPolicy;
    private final Clock clock;

    @Override
    @Transactional
    public NotificationResult record(UUID userId, NotificationType type, String title, String message,
                                     UUID referenceId, String referenceType, UUID eventId) {
        Notification notification = Notification.create(
            userId, type, title, message, referenceId, referenceType, eventId, clock.instant());
        return NotificationResult.from(repository.save(notification));
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationListResult list(CurrentActor actor, boolean unreadOnly, int page, int size) {
        accessPolicy.requireIdentified(actor);
        List<NotificationResult> items = repository
            .findByUser(actor.userId(), unreadOnly, page * size, size).stream()
            .map(NotificationResult::from)
            .toList();
        long total = repository.countByUser(actor.userId(), unreadOnly);
        return new NotificationListResult(items, total);
    }

    @Override
    @Transactional
    public NotificationResult markRead(CurrentActor actor, UUID notificationId) {
        accessPolicy.requireIdentified(actor);
        Notification notification = repository.findById(notificationId)
            .orElseThrow(() -> new NotificationNotFoundException("Уведомление не найдено: " + notificationId));
        accessPolicy.requireOwnerOrAdmin(actor, notification.userId());
        if (notification.markRead(clock.instant())) {
            repository.save(notification);
        }
        return NotificationResult.from(notification);
    }

    @Override
    @Transactional
    public void markAllRead(CurrentActor actor) {
        accessPolicy.requireIdentified(actor);
        repository.markAllRead(actor.userId(), clock.instant());
    }

    @Override
    @Transactional(readOnly = true)
    public long unreadCount(CurrentActor actor) {
        accessPolicy.requireIdentified(actor);
        return repository.countByUser(actor.userId(), true);
    }
}
