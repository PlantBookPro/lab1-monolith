package com.plantarena.tournaments.infrastructure.persistence;

import com.plantarena.shared.event.OutboxEvent;
import com.plantarena.shared.event.OutboxStore;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
@RequiredArgsConstructor
public class JdbcOutboxRepository implements OutboxStore {

    private final JdbcClient jdbcClient;

    @Override
    public void save(OutboxEvent event) {
        jdbcClient.sql("""
                INSERT INTO tournaments.outbox_event (id, topic, partition_key, event_type, payload, created_at)
                VALUES (:id, :topic, :partitionKey, :eventType, :payload, :createdAt)
                """)
            .param("id", event.id())
            .param("topic", event.topic())
            .param("partitionKey", event.partitionKey())
            .param("eventType", event.eventType())
            .param("payload", event.payload())
            .param("createdAt", Timestamp.from(event.createdAt()))
            .update();
    }

    @Override
    @Transactional(readOnly = true)
    public List<OutboxEvent> findUnpublished(int limit) {
        return jdbcClient.sql("""
                SELECT id, topic, partition_key, event_type, payload, created_at
                FROM tournaments.outbox_event
                WHERE published_at IS NULL
                ORDER BY created_at ASC
                LIMIT :limit
                """)
            .param("limit", limit)
            .query((rs, rowNum) -> new OutboxEvent(
                rs.getObject("id", UUID.class),
                rs.getString("topic"),
                rs.getString("partition_key"),
                rs.getString("event_type"),
                rs.getString("payload"),
                rs.getTimestamp("created_at").toInstant()))
            .list();
    }

    @Override
    public void markPublished(UUID id, Instant publishedAt) {
        jdbcClient.sql("""
                UPDATE tournaments.outbox_event
                SET published_at = :publishedAt
                WHERE id = :id
                """)
            .param("id", id)
            .param("publishedAt", Timestamp.from(publishedAt))
            .update();
    }
}
