package com.plantarena.notifications.application;

import com.plantarena.notifications.application.dto.NotificationResult;
import com.plantarena.notifications.application.gateway.NotificationRepository;
import com.plantarena.notifications.application.usecase.NotificationService;
import com.plantarena.notifications.domain.Notification;
import com.plantarena.notifications.domain.NotificationNotFoundException;
import com.plantarena.notifications.domain.NotificationType;
import com.plantarena.shared.security.AccessDeniedException;
import com.plantarena.shared.security.AppRole;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.security.NotIdentifiedException;
import com.plantarena.shared.transaction.TransactionExecutor;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NotificationServiceTest {

    private static final Instant NOW = Instant.parse("2026-10-01T10:00:00Z");

    private final InMemoryNotificationRepo repo = new InMemoryNotificationRepo();
    private final NotificationService service = new NotificationService(
        repo, TransactionExecutor.direct(), Clock.fixed(NOW, ZoneOffset.UTC));

    private final CurrentActor alice = CurrentActor.identified(UUID.randomUUID(), EnumSet.of(AppRole.USER));
    private final CurrentActor bob = CurrentActor.identified(UUID.randomUUID(), EnumSet.of(AppRole.USER));

    @Test
    void record_list_and_mark_read() {
        NotificationResult first = service.record(
            alice.userId(), NotificationType.MODERATION_APPROVED,
            "Одобрено", "Растение одобрено", UUID.randomUUID(), "PLANT", UUID.randomUUID());
        service.record(
            alice.userId(), NotificationType.INVITATION_CREATED,
            "Приглашение", "Вас пригласили", UUID.randomUUID(), "INVITATION", UUID.randomUUID());

        assertThat(service.unreadCount(alice)).isEqualTo(2);
        assertThat(service.list(alice, false, 0, 20).total()).isEqualTo(2);

        NotificationResult marked = service.markRead(alice, first.id());
        assertThat(marked.read()).isTrue();
        assertThat(marked.readAt()).isEqualTo(NOW);
        assertThat(service.unreadCount(alice)).isEqualTo(1);
        assertThat(service.list(alice, true, 0, 20).items()).hasSize(1);

        service.markAllRead(alice);
        assertThat(service.unreadCount(alice)).isZero();
    }

    @Test
    void guest_and_foreign_user_rejected() {
        NotificationResult n = service.record(
            alice.userId(), NotificationType.PLANT_DIED,
            "Погибло", "Растение погибло", UUID.randomUUID(), "PLANT", UUID.randomUUID());

        assertThatThrownBy(() -> service.list(CurrentActor.guest(), false, 0, 20))
            .isInstanceOf(NotIdentifiedException.class);
        assertThatThrownBy(() -> service.markRead(bob, n.id()))
            .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.markRead(alice, UUID.randomUUID()))
            .isInstanceOf(NotificationNotFoundException.class);
    }

    private static final class InMemoryNotificationRepo implements NotificationRepository {
        final Map<UUID, Notification> store = new HashMap<>();

        @Override
        public Notification save(Notification notification) {
            store.put(notification.id(), notification);
            return notification;
        }

        @Override
        public Optional<Notification> findById(UUID id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public List<Notification> findByUser(UUID userId, boolean unreadOnly, int offset, int limit) {
            return store.values().stream()
                .filter(n -> n.userId().equals(userId) && (!unreadOnly || !n.read()))
                .sorted(Comparator.comparing(Notification::createdAt).reversed())
                .skip(offset).limit(limit).toList();
        }

        @Override
        public long countByUser(UUID userId, boolean unreadOnly) {
            return store.values().stream()
                .filter(n -> n.userId().equals(userId) && (!unreadOnly || !n.read()))
                .count();
        }

        @Override
        public int markAllRead(UUID userId, Instant readAt) {
            int count = 0;
            for (Notification n : store.values()) {
                if (n.userId().equals(userId) && n.markRead(readAt)) {
                    count++;
                }
            }
            return count;
        }
    }
}
