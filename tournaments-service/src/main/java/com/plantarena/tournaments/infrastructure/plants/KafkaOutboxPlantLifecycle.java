package com.plantarena.tournaments.infrastructure.plants;

import com.plantarena.shared.event.KafkaTopics;
import com.plantarena.tournaments.infrastructure.messaging.OutboxIntegrationEventPublisher;
import com.plantarena.tournaments.application.gateway.PlantLifecycleGateway;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
@RequiredArgsConstructor
public class KafkaOutboxPlantLifecycle implements PlantLifecycleGateway {

    private final OutboxIntegrationEventPublisher outboxPublisher;

    @Override
    public void registerDeath(UUID plantId, RestrictionKind kind, Instant cooldownExpiresAt,
                              String reason, UUID sourceEntryId) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("plantId", plantId);
        payload.put("kind", kind.name());
        payload.put("cooldownExpiresAt", cooldownExpiresAt);
        payload.put("reason", reason);
        payload.put("sourceEntryId", sourceEntryId);
        outboxPublisher.enqueueCommand(
            KafkaTopics.PLANT_LIFECYCLE_V1,
            plantId,
            "RegisterPlantDeathRequested",
            payload);
    }
}
