package com.plantarena.tournaments.infrastructure.messaging;

import com.plantarena.shared.event.OutboxEvent;
import com.plantarena.shared.event.OutboxStore;
import java.time.Clock;
import java.util.List;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "plantarena.messaging.kafka.outbox-publisher-enabled",
    havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
@Slf4j
public class TournamentsOutboxPublisherJob {

    private static final int BATCH_SIZE = 100;

    private final OutboxStore outboxStore;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final Clock clock;

    @Scheduled(fixedDelayString = "${plantarena.messaging.outbox.poll-interval-ms:500}")
    public void publishPending() {
        List<OutboxEvent> batch = outboxStore.findUnpublished(BATCH_SIZE);
        for (OutboxEvent event : batch) {
            try {
                kafkaTemplate.send(event.topic(), event.partitionKey(), event.payload())
                    .get(10, TimeUnit.SECONDS);
                outboxStore.markPublished(event.id(), clock.instant());
            } catch (Exception e) {
                log.warn("Не удалось отправить outbox-событие {} ({}) в Kafka {}: {}",
                    event.id(), event.eventType(), event.topic(), e.getMessage());
                break;
            }
        }
    }
}
