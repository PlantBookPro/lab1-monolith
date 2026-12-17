package com.plantarena.plants.infrastructure.messaging;

import com.plantarena.plants.api.ModerationAlreadyDecidedException;
import com.plantarena.plants.api.PlantEligibility;
import com.plantarena.plants.api.PlantLifecycle;
import com.plantarena.plants.api.PlantModeration;
import com.plantarena.plants.api.PlantNotFoundException;
import com.plantarena.shared.event.InboxStore;
import com.plantarena.shared.event.KafkaTopics;
import java.time.Clock;
import java.time.Instant;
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
public class PlantsKafkaConsumer {

    private final InboxStore inboxStore;
    private final PlantModeration plantModeration;
    private final PlantLifecycle plantLifecycle;
    private final PlantEligibility plantEligibility;
    private final TransactionTemplate transactionTemplate;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @KafkaListener(topics = KafkaTopics.PLANT_MODERATION_V1, groupId = "${spring.application.name}")
    public void onModerationTopic(String message) {
        JsonNode root = objectMapper.readTree(message);
        String eventType = root.path("eventType").asString();
        if (!"ModerationDecisionRecorded".equals(eventType)) {
            return;
        }
        UUID eventId = UUID.fromString(root.path("eventId").asString());
        JsonNode payload = root.path("payload");
        UUID plantId = UUID.fromString(payload.path("plantId").asString());
        String decision = payload.path("decision").asString();
        String reason = payload.path("reason").asString(null);

        transactionTemplate.executeWithoutResult(status -> {
            if (!inboxStore.tryMarkProcessed(eventId, eventType, clock.instant())) {
                return;
            }
            try {
                plantModeration.recordDecision(plantId, PlantModeration.Decision.valueOf(decision), reason);
            } catch (ModerationAlreadyDecidedException | PlantNotFoundException stale) {
                log.info("Пропущено устаревшее решение модерации для растения {}: {}",
                    plantId, stale.getMessage());
            }
        });
    }

    @KafkaListener(topics = KafkaTopics.PLANT_LIFECYCLE_V1, groupId = "${spring.application.name}")
    public void onLifecycleTopic(String message) {
        JsonNode root = objectMapper.readTree(message);
        String eventType = root.path("eventType").asString();
        UUID eventId = UUID.fromString(root.path("eventId").asString());
        JsonNode payload = root.path("payload");

        if ("RegisterPlantDeathRequested".equals(eventType)) {
            UUID plantId = UUID.fromString(payload.path("plantId").asString());
            PlantLifecycle.RestrictionKind kind =
                PlantLifecycle.RestrictionKind.valueOf(payload.path("kind").asString());
            JsonNode cooldownNode = payload.path("cooldownExpiresAt");
            Instant cooldownExpiresAt = cooldownNode.isMissingNode() || cooldownNode.isNull()
                ? null : Instant.parse(cooldownNode.asString());
            String reason = payload.path("reason").asString();
            UUID sourceEntryId = UUID.fromString(payload.path("sourceEntryId").asString());

            transactionTemplate.executeWithoutResult(status -> {
                if (!inboxStore.tryMarkProcessed(eventId, eventType, clock.instant())) {
                    return;
                }
                try {
                    plantLifecycle.registerDeath(plantId, kind, cooldownExpiresAt, reason, sourceEntryId);
                } catch (PlantNotFoundException missing) {
                    log.warn("Растение {} не найдено при регистрации гибели: {}",
                        plantId, missing.getMessage());
                }
            });
        } else if ("ReleasePlantReservationRequested".equals(eventType)) {
            UUID reservationId = UUID.fromString(payload.path("reservationId").asString());
            transactionTemplate.executeWithoutResult(status -> {
                if (!inboxStore.tryMarkProcessed(eventId, eventType, clock.instant())) {
                    return;
                }
                plantEligibility.releaseReservation(reservationId);
            });
        }
    }
}
