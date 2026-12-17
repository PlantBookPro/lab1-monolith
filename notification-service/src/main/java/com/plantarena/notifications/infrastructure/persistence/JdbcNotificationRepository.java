package com.plantarena.notifications.infrastructure.persistence;

import com.plantarena.notifications.application.gateway.NotificationRepository;
import com.plantarena.notifications.domain.Notification;
import com.plantarena.notifications.domain.NotificationType;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
@RequiredArgsConstructor
public class JdbcNotificationRepository implements NotificationRepository {

    private final JdbcClient jdbcClient;

    @Override
    public Notification save(Notification n) {
        int updated = jdbcClient.sql("""
                UPDATE notifications.notification
                SET is_read = :read,
                    read_at = :readAt
                WHERE id = :id
                """)
            .param("id", n.id())
            .param("read", n.read())
            .param("readAt", n.readAt() != null ? Timestamp.from(n.readAt()) : null)
            .update();
        if (updated == 0) {
            jdbcClient.sql("""
                    INSERT INTO notifications.notification
                        (id, user_id, type, title, message, reference_id, reference_type,
                         event_id, is_read, created_at, read_at)
                    VALUES
                        (:id, :userId, :type, :title, :message, :referenceId, :referenceType,
                         :eventId, :read, :createdAt, :readAt)
                    """)
                .param("id", n.id())
                .param("userId", n.userId())
                .param("type", n.type().name())
                .param("title", n.title())
                .param("message", n.message())
                .param("referenceId", n.referenceId())
                .param("referenceType", n.referenceType())
                .param("eventId", n.eventId())
                .param("read", n.read())
                .param("createdAt", Timestamp.from(n.createdAt()))
                .param("readAt", n.readAt() != null ? Timestamp.from(n.readAt()) : null)
                .update();
        }
        return n;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Notification> findById(UUID id) {
        return jdbcClient.sql("""
                SELECT id, user_id, type, title, message, reference_id, reference_type,
                       event_id, is_read, created_at, read_at
                FROM notifications.notification
                WHERE id = :id
                """)
            .param("id", id)
            .query(this::mapRow)
            .optional();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Notification> findByUser(UUID userId, boolean unreadOnly, int offset, int limit) {
        String sql = unreadOnly
            ? """
                SELECT id, user_id, type, title, message, reference_id, reference_type,
                       event_id, is_read, created_at, read_at
                FROM notifications.notification
                WHERE user_id = :userId AND is_read = false
                ORDER BY created_at DESC, id DESC
                LIMIT :limit OFFSET :offset
                """
            : """
                SELECT id, user_id, type, title, message, reference_id, reference_type,
                       event_id, is_read, created_at, read_at
                FROM notifications.notification
                WHERE user_id = :userId
                ORDER BY created_at DESC, id DESC
                LIMIT :limit OFFSET :offset
                """;
        return jdbcClient.sql(sql)
            .param("userId", userId)
            .param("limit", limit)
            .param("offset", offset)
            .query(this::mapRow)
            .list();
    }

    @Override
    @Transactional(readOnly = true)
    public long countByUser(UUID userId, boolean unreadOnly) {
        String sql = unreadOnly
            ? "SELECT COUNT(*) FROM notifications.notification WHERE user_id = :userId AND is_read = false"
            : "SELECT COUNT(*) FROM notifications.notification WHERE user_id = :userId";
        return jdbcClient.sql(sql)
            .param("userId", userId)
            .query(Long.class)
            .single();
    }

    @Override
    public int markAllRead(UUID userId, Instant readAt) {
        return jdbcClient.sql("""
                UPDATE notifications.notification
                SET is_read = true, read_at = :readAt
                WHERE user_id = :userId AND is_read = false
                """)
            .param("userId", userId)
            .param("readAt", Timestamp.from(readAt))
            .update();
    }

    private Notification mapRow(ResultSet rs, int rowNum) throws SQLException {
        Timestamp readAtTs = rs.getTimestamp("read_at");
        return new Notification(
            rs.getObject("id", UUID.class),
            rs.getObject("user_id", UUID.class),
            NotificationType.valueOf(rs.getString("type")),
            rs.getString("title"),
            rs.getString("message"),
            rs.getObject("reference_id", UUID.class),
            rs.getString("reference_type"),
            rs.getObject("event_id", UUID.class),
            rs.getBoolean("is_read"),
            rs.getTimestamp("created_at").toInstant(),
            readAtTs != null ? readAtTs.toInstant() : null);
    }
}
