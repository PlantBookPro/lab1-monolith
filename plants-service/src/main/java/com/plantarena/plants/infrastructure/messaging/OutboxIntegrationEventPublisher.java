package com.plantarena.plants.infrastructure.messaging;

import com.plantarena.plants.api.event.PlantDiedEvent;
import com.plantarena.plants.api.event.PlantModerationDecidedEvent;
import com.plantarena.plants.api.event.PlantSubmittedEvent;
import com.plantarena.shared.event.IntegrationEvent;
import com.plantarena.shared.event.IntegrationEventPublisher;
import com.plantarena.shared.event.KafkaTopics;
import com.plantarena.shared.event.OutboxEvent;
import com.plantarena.shared.event.OutboxStore;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class OutboxIntegrationEventPublisher implements IntegrationEventPublisher {

    private final OutboxStore outboxStore;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Override
    public void publish(IntegrationEvent event) {
        String topic = resolveTopic(event);
        String payload = objectMapper.writeValueAsString(event);
        Instant now = event.occurredAt() != null ? event.occurredAt() : clock.instant();
        outboxStore.save(new OutboxEvent(
            event.eventId(),
            topic,
            event.aggregateId().toString(),
            event.eventType(),
            payload,
            now));
    }

    public void enqueueCommand(String topic, UUID partitionKey, String eventType, Object payload) {
        Instant now = clock.instant();
        UUID eventId = UUID.randomUUID();
        String json = objectMapper.writeValueAsString(Map.of(
            "eventId", eventId,
            "eventType", eventType,
            "schemaVersion", 1,
            "aggregateId", partitionKey,
            "aggregateVersion", 0L,
            "occurredAt", now,
            "correlationId", eventId,
            "payload", payload));
        outboxStore.save(new OutboxEvent(
            eventId,
            topic,
            partitionKey.toString(),
            eventType,
            json,
            now));
    }

    private String resolveTopic(IntegrationEvent event) {
        if (event instanceof PlantSubmittedEvent || event instanceof PlantModerationDecidedEvent) {
            return KafkaTopics.PLANT_MODERATION_V1;
        }
        if (event instanceof PlantDiedEvent) {
            return KafkaTopics.PLANT_LIFECYCLE_V1;
        }
        throw new IllegalArgumentException("Неизвестный тип интеграционного события plants: "
            + event.getClass().getName());
    }
}
