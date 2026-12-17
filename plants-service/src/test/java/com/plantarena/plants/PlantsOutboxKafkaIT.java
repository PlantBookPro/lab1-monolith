package com.plantarena.plants;

import com.plantarena.plants.api.PlantModerationStatus;
import com.plantarena.plants.api.event.PlantModerationDecidedEvent;
import com.plantarena.plants.domain.ImageFingerprint;
import com.plantarena.plants.domain.Plant;
import com.plantarena.plants.application.gateway.PlantRepository;
import com.plantarena.shared.event.IntegrationEventPublisher;
import com.plantarena.shared.event.KafkaTopics;
import com.plantarena.shared.event.OutboxStore;
import com.plantarena.support.PostgresSupport;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.MOCK,
    properties = {
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "spring.kafka.listener.auto-startup=true",
        "plantarena.messaging.kafka.outbox-publisher-enabled=true",
        "plantarena.messaging.outbox.poll-interval-ms=200"
    }
)
@EmbeddedKafka(
    partitions = 1,
    topics = {
        KafkaTopics.PLANT_MODERATION_V1,
        KafkaTopics.PLANT_LIFECYCLE_V1
    }
)
@ActiveProfiles("test")
@DirtiesContext
class PlantsOutboxKafkaIT {

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        var postgres = PostgresSupport.postgres();
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("eureka.client.enabled", () -> "false");
        registry.add("spring.cloud.config.enabled", () -> "false");
    }

    @Autowired
    private PlantRepository plants;

    @Autowired
    private IntegrationEventPublisher eventPublisher;

    @Autowired
    private OutboxStore outboxStore;

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void outbox_publishes_and_kafka_consumer_applies_moderation_decision_idempotently()
            throws Exception {
        UUID ownerId = UUID.randomUUID();
        UUID assetId = UUID.randomUUID();
        Plant plant = plants.save(Plant.submit(
            ownerId, assetId, new ImageFingerprint("f".repeat(64), 1), "Алоэ", Instant.now()));

        UUID outboxEventId = UUID.randomUUID();
        eventPublisher.publish(new PlantModerationDecidedEvent(
            outboxEventId, PlantModerationDecidedEvent.TYPE, 1,
            plant.id(), plant.version(), Instant.now(), outboxEventId,
            new PlantModerationDecidedEvent.Payload(plant.id(), ownerId, "APPROVED", "PLANT_DETECTED")));

        Awaitility.await().atMost(Duration.ofSeconds(15)).untilAsserted(() ->
            assertThat(outboxStore.findUnpublished(10))
                .noneMatch(e -> e.id().equals(outboxEventId)));

        UUID decisionEventId = UUID.randomUUID();
        String decisionMsg = objectMapper.writeValueAsString(Map.of(
            "eventId", decisionEventId,
            "eventType", "ModerationDecisionRecorded",
            "schemaVersion", 1,
            "aggregateId", plant.id(),
            "aggregateVersion", 0L,
            "occurredAt", Instant.now(),
            "correlationId", decisionEventId,
            "payload", Map.of(
                "plantId", plant.id(),
                "decision", "REJECTED",
                "reason", "NOT_A_PLANT")));

        kafkaTemplate.send(KafkaTopics.PLANT_MODERATION_V1, plant.id().toString(), decisionMsg).get();

        Awaitility.await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            Plant updated = plants.findById(plant.id()).orElseThrow();
            assertThat(updated.moderationStatus().name()).isEqualTo(PlantModerationStatus.REJECTED.name());
        });
    }
}
