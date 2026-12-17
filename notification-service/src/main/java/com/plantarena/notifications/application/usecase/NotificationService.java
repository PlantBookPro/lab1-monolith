package com.plantarena.notifications.application.usecase;

import com.plantarena.notifications.application.dto.NotificationResult;
import com.plantarena.notifications.application.gateway.NotificationRepository;
import com.plantarena.notifications.application.policy.NotificationsAccessPolicy;
import com.plantarena.notifications.domain.Notification;
import com.plantarena.notifications.domain.NotificationNotFoundException;
import com.plantarena.notifications.domain.NotificationType;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.transaction.TransactionExecutor;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

public class NotificationService implements RecordNotificationUseCase, ListNotificationsUseCase,
        MarkNotificationReadUseCase, GetUnreadCountUseCase {

    private final NotificationRepository repository;
    private final TransactionExecutor tx;
    private final Clock clock;

    public NotificationService(NotificationRepository repository, TransactionExecutor tx, Clock clock) {
        this.repository = repository;
        this.tx = tx;
        this.clock = clock;
    }

    @Override
    public NotificationResult record(UUID userId, NotificationType type, String title, String message,
                                     UUID referenceId, String referenceType, UUID eventId) {
        return tx.execute(() -> {
            Notification notification = Notification.create(
                userId, type, title, message, referenceId, referenceType, eventId, clock.instant());
            return NotificationResult.from(repository.save(notification));
        });
    }

    @Override
    public NotificationListResult list(CurrentActor actor, boolean unreadOnly, int page, int size) {
        NotificationsAccessPolicy.requireIdentified(actor);
        return tx.executeReadOnly(() -> {
            List<NotificationResult> items = repository
                .findByUser(actor.userId(), unreadOnly, page * size, size).stream()
                .map(NotificationResult::from)
                .toList();
            long total = repository.countByUser(actor.userId(), unreadOnly);
            return new NotificationListResult(items, total);
        });
    }

    @Override
    public NotificationResult markRead(CurrentActor actor, UUID notificationId) {
        NotificationsAccessPolicy.requireIdentified(actor);
        return tx.execute(() -> {
            Notification notification = repository.findById(notificationId)
                .orElseThrow(() -> new NotificationNotFoundException("Уведомление не найдено: " + notificationId));
            NotificationsAccessPolicy.requireOwnerOrAdmin(actor, notification.userId());
            if (notification.markRead(clock.instant())) {
                repository.save(notification);
            }
            return NotificationResult.from(notification);
        });
    }

    @Override
    public void markAllRead(CurrentActor actor) {
        NotificationsAccessPolicy.requireIdentified(actor);
        tx.run(() -> repository.markAllRead(actor.userId(), clock.instant()));
    }

    @Override
    public long unreadCount(CurrentActor actor) {
        NotificationsAccessPolicy.requireIdentified(actor);
        return tx.executeReadOnly(() -> repository.countByUser(actor.userId(), true));
    }
}
