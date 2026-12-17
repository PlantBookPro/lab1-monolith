package com.plantarena.moderation.infrastructure.plants;

import com.plantarena.moderation.application.gateway.PlantModerationGateway;
import com.plantarena.shared.event.KafkaTopics;
import com.plantarena.shared.event.OutboxEvent;
import com.plantarena.shared.event.OutboxStore;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@Primary
@ConditionalOnProperty(name = "plantarena.messaging.kafka.enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class KafkaOutboxPlantModerationGateway implements PlantModerationGateway {

    private static final String EVENT_TYPE = "ModerationDecisionRecorded";

    private final OutboxStore outboxStore;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Override
    public void recordDecision(UUID plantId, Decision decision, String reason) {
        Instant now = clock.instant();
        UUID eventId = UUID.randomUUID();
        String payloadJson = objectMapper.writeValueAsString(Map.of(
            "eventId", eventId,
            "eventType", EVENT_TYPE,
            "schemaVersion", 1,
            "aggregateId", plantId,
            "aggregateVersion", 0L,
            "occurredAt", now,
            "correlationId", eventId,
            "payload", Map.of(
                "plantId", plantId,
                "decision", decision.name(),
                "reason", reason != null ? reason : "")));
        outboxStore.save(new OutboxEvent(
            eventId,
            KafkaTopics.PLANT_MODERATION_V1,
            plantId.toString(),
            EVENT_TYPE,
            payloadJson,
            now));
    }
}
