CREATE TABLE notifications.notification (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    type VARCHAR(64) NOT NULL,
    title VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,
    reference_id UUID,
    reference_type VARCHAR(64),
    event_id UUID,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    read_at TIMESTAMPTZ
);

CREATE INDEX idx_notification_user_created
    ON notifications.notification (user_id, created_at DESC, id DESC);

CREATE INDEX idx_notification_user_unread
    ON notifications.notification (user_id, created_at DESC)
    WHERE is_read = FALSE;

CREATE TABLE notifications.inbox_event (
    event_id UUID PRIMARY KEY,
    event_type VARCHAR(255) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL
);
