CREATE TABLE files.stored_file (
    id UUID PRIMARY KEY,
    owner_id UUID NOT NULL,
    storage_key VARCHAR(255) NOT NULL UNIQUE,
    original_filename VARCHAR(255) NOT NULL,
    content_type VARCHAR(128) NOT NULL,
    byte_size BIGINT NOT NULL CHECK (byte_size > 0),
    sha256 VARCHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_stored_file_owner_created ON files.stored_file (owner_id, created_at DESC, id DESC);
