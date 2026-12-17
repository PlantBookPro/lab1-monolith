package com.plantarena.notifications;

import com.plantarena.notifications.application.gateway.NotificationRepository;
import com.plantarena.notifications.domain.NotificationType;
import com.plantarena.shared.event.KafkaTopics;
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
        "spring.kafka.listener.auto-startup=true"
    }
)
@EmbeddedKafka(
    partitions = 1,
    topics = {
        KafkaTopics.PLANT_MODERATION_V1,
        KafkaTopics.PLANT_LIFECYCLE_V1,
        KafkaTopics.TOURNAMENT_LIFECYCLE_V1,
        KafkaTopics.NOTIFICATION_REQUESTS_V1
    }
)
@ActiveProfiles("test")
@DirtiesContext
class NotificationKafkaIT {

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
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void consumes_events_across_topics_and_deduplicates_by_event_id() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID moderationEventId = UUID.randomUUID();
        UUID plantId = UUID.randomUUID();

        String moderationMsg = objectMapper.writeValueAsString(Map.of(
            "eventId", moderationEventId,
            "eventType", "PlantModerationDecided",
            "schemaVersion", 1,
            "aggregateId", plantId,
            "aggregateVersion", 1L,
            "occurredAt", Instant.now(),
            "correlationId", moderationEventId,
            "payload", Map.of(
                "plantId", plantId,
                "ownerId", userId,
                "decision", "APPROVED",
                "reason", "PLANT_DETECTED")));

        // Отправляем одно и то же событие дважды — inbox должен дедуплицировать
        kafkaTemplate.send(KafkaTopics.PLANT_MODERATION_V1, plantId.toString(), moderationMsg).get();
        kafkaTemplate.send(KafkaTopics.PLANT_MODERATION_V1, plantId.toString(), moderationMsg).get();

        UUID inviteEventId = UUID.randomUUID();
        UUID invitationId = UUID.randomUUID();
        UUID tournamentId = UUID.randomUUID();
        String inviteMsg = objectMapper.writeValueAsString(Map.of(
            "eventId", inviteEventId,
            "eventType", "InvitationCreated",
            "schemaVersion", 1,
            "aggregateId", invitationId,
            "aggregateVersion", 1L,
            "occurredAt", Instant.now(),
            "correlationId", inviteEventId,
            "payload", Map.of(
                "invitationId", invitationId,
                "tournamentId", tournamentId,
                "userId", userId)));
        kafkaTemplate.send(KafkaTopics.TOURNAMENT_LIFECYCLE_V1, invitationId.toString(), inviteMsg).get();

        Awaitility.await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            var list = notificationRepository.findByUser(userId, false, 0, 20);
            assertThat(list).hasSize(2);
            assertThat(list).extracting(n -> n.type())
                .containsExactlyInAnyOrder(
                    NotificationType.MODERATION_APPROVED,
                    NotificationType.INVITATION_CREATED);
        });
    }
}
