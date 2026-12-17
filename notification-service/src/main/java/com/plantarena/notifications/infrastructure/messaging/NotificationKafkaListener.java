package com.plantarena.notifications.infrastructure.messaging;

import com.plantarena.notifications.application.usecase.RecordNotificationUseCase;
import com.plantarena.notifications.domain.NotificationType;
import com.plantarena.shared.event.InboxStore;
import com.plantarena.shared.event.KafkaTopics;
import java.time.Clock;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationKafkaListener {

    private final InboxStore inboxStore;
    private final RecordNotificationUseCase recordNotification;
    private final TransactionTemplate transactionTemplate;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @KafkaListener(topics = KafkaTopics.PLANT_MODERATION_V1, groupId = "${spring.application.name}")
    public void onPlantModeration(String message) {
        JsonNode root = objectMapper.readTree(message);
        String eventType = root.path("eventType").asString();
        if (!"PlantModerationDecided".equals(eventType)) {
            return;
        }
        UUID eventId = UUID.fromString(root.path("eventId").asString());
        JsonNode payload = root.path("payload");
        UUID plantId = UUID.fromString(payload.path("plantId").asString());
        UUID ownerId = UUID.fromString(payload.path("ownerId").asString());
        String decision = payload.path("decision").asString();
        String reason = payload.path("reason").asString("");

        boolean approved = "APPROVED".equals(decision);
        NotificationType type = approved
            ? NotificationType.MODERATION_APPROVED
            : NotificationType.MODERATION_REJECTED;
        String title = approved ? "Растение прошло модерацию" : "Растение отклонено модерацией";
        String text = approved
            ? "Ваше растение одобрено и может участвовать в турнирах."
            : "Ваше растение отклонено: " + reason;

        recordIdempotently(eventId, eventType, ownerId, type, title, text, plantId, "PLANT");
    }

    @KafkaListener(topics = KafkaTopics.PLANT_LIFECYCLE_V1, groupId = "${spring.application.name}")
    public void onPlantLifecycle(String message) {
        JsonNode root = objectMapper.readTree(message);
        String eventType = root.path("eventType").asString();
        if (!"PlantDied".equals(eventType)) {
            return;
        }
        UUID eventId = UUID.fromString(root.path("eventId").asString());
        JsonNode payload = root.path("payload");
        UUID plantId = UUID.fromString(payload.path("plantId").asString());
        UUID ownerId = UUID.fromString(payload.path("ownerId").asString());
        String kind = payload.path("restrictionKind").asString();

        recordIdempotently(
            eventId, eventType, ownerId, NotificationType.PLANT_DIED,
            "Растение выбыло и погибло",
            "Ваше растение погибло по итогам раунда (ограничение изображения: " + kind + ").",
            plantId, "PLANT");
    }

    @KafkaListener(topics = KafkaTopics.TOURNAMENT_LIFECYCLE_V1, groupId = "${spring.application.name}")
    public void onTournamentLifecycle(String message) {
        JsonNode root = objectMapper.readTree(message);
        String eventType = root.path("eventType").asString();
        UUID eventId = UUID.fromString(root.path("eventId").asString());
        JsonNode payload = root.path("payload");

        switch (eventType) {
            case "InvitationCreated" -> {
                UUID invitationId = UUID.fromString(payload.path("invitationId").asString());
                UUID tournamentId = UUID.fromString(payload.path("tournamentId").asString());
                UUID userId = UUID.fromString(payload.path("userId").asString());
                recordIdempotently(
                    eventId, eventType, userId, NotificationType.INVITATION_CREATED,
                    "Новое приглашение в турнир",
                    "Вас пригласили в закрытый турнир " + tournamentId + ".",
                    invitationId, "INVITATION");
            }
            case "TournamentStarted" -> {
                UUID tournamentId = UUID.fromString(payload.path("tournamentId").asString());
                UUID creatorId = UUID.fromString(payload.path("creatorId").asString());
                recordIdempotently(
                    eventId, eventType, creatorId, NotificationType.TOURNAMENT_STARTED,
                    "Турнир начался",
                    "Созданный вами турнир " + tournamentId + " успешно стартовал.",
                    tournamentId, "TOURNAMENT");
            }
            case "EntryEliminated" -> {
                UUID tournamentId = UUID.fromString(payload.path("tournamentId").asString());
                UUID userId = UUID.fromString(payload.path("userId").asString());
                int windowSeq = payload.path("windowSequence").asInt();
                recordIdempotently(
                    eventId, eventType, userId, NotificationType.ENTRY_ELIMINATED,
                    "Выбывание из раунда",
                    "Ваша заявка выбыла в раунде №" + windowSeq + " турнира " + tournamentId + ".",
                    tournamentId, "TOURNAMENT");
            }
            case "TournamentFinished" -> {
                UUID tournamentId = UUID.fromString(payload.path("tournamentId").asString());
                UUID winnerUserId = UUID.fromString(payload.path("winnerUserId").asString());
                recordIdempotently(
                    eventId, eventType, winnerUserId, NotificationType.TOURNAMENT_FINISHED,
                    "Победа в турнире!",
                    "Поздравляем! Ваше растение победило в турнире " + tournamentId + ".",
                    tournamentId, "TOURNAMENT");
            }
            default -> {
                // VotingWindowOpened / VotingWindowClosed потребляет feed-service
            }
        }
    }

    @KafkaListener(topics = KafkaTopics.NOTIFICATION_REQUESTS_V1, groupId = "${spring.application.name}")
    public void onNotificationRequest(String message) {
        JsonNode root = objectMapper.readTree(message);
        String eventType = root.path("eventType").asString("NotificationRequested");
        UUID eventId = UUID.fromString(root.path("eventId").asString());
        JsonNode payload = root.path("payload");
        UUID userId = UUID.fromString(payload.path("userId").asString());
        NotificationType type = NotificationType.valueOf(payload.path("type").asString("SYSTEM"));
        String title = payload.path("title").asString();
        String text = payload.path("message").asString();
        JsonNode refNode = payload.path("referenceId");
        UUID referenceId = refNode.isMissingNode() || refNode.isNull()
            ? null : UUID.fromString(refNode.asString());
        String referenceType = payload.path("referenceType").asString(null);

        recordIdempotently(eventId, eventType, userId, type, title, text, referenceId, referenceType);
    }

    private void recordIdempotently(UUID eventId, String eventType, UUID userId, NotificationType type,
                                    String title, String text, UUID referenceId, String referenceType) {
        transactionTemplate.executeWithoutResult(status -> {
            if (!inboxStore.tryMarkProcessed(eventId, eventType, clock.instant())) {
                return;
            }
            recordNotification.record(userId, type, title, text, referenceId, referenceType, eventId);
        });
    }
}
