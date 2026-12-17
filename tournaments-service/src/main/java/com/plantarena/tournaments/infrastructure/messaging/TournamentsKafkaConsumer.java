package com.plantarena.tournaments.infrastructure.messaging;

import com.plantarena.shared.event.InboxStore;
import com.plantarena.shared.event.KafkaTopics;
import com.plantarena.tournaments.application.usecase.OnPlantModerationDecidedUseCase;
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
public class TournamentsKafkaConsumer {

    private final InboxStore inboxStore;
    private final OnPlantModerationDecidedUseCase onPlantModerationDecided;
    private final TransactionTemplate transactionTemplate;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @KafkaListener(topics = KafkaTopics.PLANT_MODERATION_V1, groupId = "${spring.application.name}")
    public void onModerationTopic(String message) {
        JsonNode root = objectMapper.readTree(message);
        String eventType = root.path("eventType").asString();
        if (!"PlantModerationDecided".equals(eventType)) {
            return;
        }
        UUID eventId = UUID.fromString(root.path("eventId").asString());
        JsonNode payload = root.path("payload");
        UUID plantId = UUID.fromString(payload.path("plantId").asString());
        String decision = payload.path("decision").asString();

        transactionTemplate.executeWithoutResult(status -> {
            if (!inboxStore.tryMarkProcessed(eventId, eventType, clock.instant())) {
                return;
            }
            onPlantModerationDecided.onPlantModerationDecided(plantId, decision);
        });
    }
}
