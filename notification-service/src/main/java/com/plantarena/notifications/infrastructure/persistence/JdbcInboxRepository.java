package com.plantarena.notifications.infrastructure.persistence;

import com.plantarena.shared.event.InboxStore;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
@RequiredArgsConstructor
public class JdbcInboxRepository implements InboxStore {

    private final JdbcClient jdbcClient;

    @Override
    public boolean tryMarkProcessed(UUID eventId, String eventType, Instant processedAt) {
        int inserted = jdbcClient.sql("""
                INSERT INTO notifications.inbox_event (event_id, event_type, processed_at)
                VALUES (:eventId, :eventType, :processedAt)
                ON CONFLICT (event_id) DO NOTHING
                """)
            .param("eventId", eventId)
            .param("eventType", eventType)
            .param("processedAt", Timestamp.from(processedAt))
            .update();
        return inserted == 1;
    }
}
