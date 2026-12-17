package com.plantarena.shared.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Порт идемпотентной обработки входящих интеграционных событий (consumer inbox).
 */
public interface InboxStore {

    /**
     * Пытается зафиксировать обработку события в текущей транзакции.
     *
     * @return {@code true}, если событие ещё не обрабатывалось; {@code false} при дубликате.
     */
    boolean tryMarkProcessed(UUID eventId, String eventType, Instant processedAt);
}
