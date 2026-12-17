package com.plantarena.shared.event;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Порт хранения транзакционного outbox (реализуется в adapter.out.persistence).
 */
public interface OutboxStore {

    void save(OutboxEvent event);

    List<OutboxEvent> findUnpublished(int limit);

    void markPublished(UUID id, Instant publishedAt);
}
