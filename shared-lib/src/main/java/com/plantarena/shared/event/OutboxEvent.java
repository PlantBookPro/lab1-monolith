package com.plantarena.shared.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Запись транзакционного outbox для надёжной публикации в Kafka.
 */
public record OutboxEvent(
    UUID id,
    String topic,
    String partitionKey,
    String eventType,
    String payload,
    Instant createdAt
) {
}
