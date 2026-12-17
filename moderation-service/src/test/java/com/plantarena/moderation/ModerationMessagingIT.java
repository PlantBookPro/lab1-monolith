package com.plantarena.moderation;

import com.plantarena.moderation.application.gateway.MediaContentGateway;
import com.plantarena.moderation.application.gateway.ModerationJobRepository;
import com.plantarena.moderation.application.gateway.PlantModerationGateway;
import com.plantarena.moderation.infrastructure.messaging.ModerationKafkaConsumer;
import com.plantarena.moderation.infrastructure.messaging.ModerationOutboxPublisherJob;
import com.plantarena.shared.event.KafkaTopics;
import com.plantarena.shared.event.OutboxStore;
import com.plantarena.support.PostgresSupport;
import java.time.Clock;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class ModerationMessagingIT {

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        var postgres = PostgresSupport.postgres();
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private ModerationKafkaConsumer consumer;

    @Autowired
    private ModerationJobRepository jobs;

    @Autowired
    private PlantModerationGateway decisions;

    @Autowired
    private OutboxStore outbox;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private Clock clock;

    @MockitoBean
    private MediaContentGateway media;

    @MockitoBean
    private KafkaTemplate<String, String> kafka;

    @Test
    void createsOneJobForARedeliveredSubmission() {
        var plant = UUID.randomUUID();
        var asset = UUID.randomUUID();
        var message = """
            {"eventType":"PlantSubmitted","eventId":"%s","payload":{"plantId":"%s","assetId":"%s"}}
            """.formatted(UUID.randomUUID(), plant, asset);

        consumer.onModerationTopic(message);
        var job = jobs.findLatestByPlantId(plant).orElseThrow();
        consumer.onModerationTopic(message);

        assertThat(job.assetId()).isEqualTo(asset);
        assertThat(jobs.findLatestByPlantId(plant).orElseThrow().id()).isEqualTo(job.id());
    }

    @Test
    void keepsDecisionPendingUntilKafkaAcknowledgesIt() {
        var plant = UUID.randomUUID();
        decisions.recordDecision(plant, PlantModerationGateway.Decision.APPROVED, null);
        var event = outbox.findUnpublished(100).stream()
            .filter(row -> row.partitionKey().equals(plant.toString())).findFirst().orElseThrow();
        assertThat(event.topic()).isEqualTo(KafkaTopics.PLANT_MODERATION_V1);
        assertThat(mapper.readTree(event.payload()).path("payload").path("decision").asString())
            .isEqualTo("APPROVED");

        when(kafka.send(event.topic(), event.partitionKey(), event.payload()))
            .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("Broker unavailable")))
            .thenReturn(CompletableFuture.completedFuture(null));

        var publisher = new ModerationOutboxPublisherJob(outbox, kafka, clock);
        publisher.publishPending();
        assertThat(outbox.findUnpublished(100)).contains(event);

        publisher.publishPending();
        assertThat(outbox.findUnpublished(100)).doesNotContain(event);
    }
}
