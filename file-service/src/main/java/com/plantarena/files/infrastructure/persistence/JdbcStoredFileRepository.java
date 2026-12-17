package com.plantarena.files.infrastructure.persistence;

import com.plantarena.files.application.gateway.StoredFileRepository;
import com.plantarena.files.domain.StoredFile;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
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
public class JdbcStoredFileRepository implements StoredFileRepository {

    private final JdbcClient jdbcClient;

    @Override
    public StoredFile save(StoredFile file) {
        jdbcClient.sql("""
                INSERT INTO files.stored_file
                    (id, owner_id, storage_key, original_filename, content_type, byte_size, sha256, created_at)
                VALUES
                    (:id, :ownerId, :storageKey, :originalFilename, :contentType, :byteSize, :sha256, :createdAt)
                """)
            .param("id", file.id())
            .param("ownerId", file.ownerId())
            .param("storageKey", file.storageKey())
            .param("originalFilename", file.originalFilename())
            .param("contentType", file.contentType())
            .param("byteSize", file.byteSize())
            .param("sha256", file.sha256())
            .param("createdAt", Timestamp.from(file.createdAt()))
            .update();
        return file;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<StoredFile> findById(UUID id) {
        return jdbcClient.sql("""
                SELECT id, owner_id, storage_key, original_filename, content_type, byte_size, sha256, created_at
                FROM files.stored_file
                WHERE id = :id
                """)
            .param("id", id)
            .query(this::mapRow)
            .optional();
    }

    @Override
    @Transactional(readOnly = true)
    public List<StoredFile> findByOwner(UUID ownerId, int offset, int limit) {
        return jdbcClient.sql("""
                SELECT id, owner_id, storage_key, original_filename, content_type, byte_size, sha256, created_at
                FROM files.stored_file
                WHERE owner_id = :ownerId
                ORDER BY created_at DESC, id DESC
                LIMIT :limit OFFSET :offset
                """)
            .param("ownerId", ownerId)
            .param("limit", limit)
            .param("offset", offset)
            .query(this::mapRow)
            .list();
    }

    @Override
    @Transactional(readOnly = true)
    public long countByOwner(UUID ownerId) {
        return jdbcClient.sql("SELECT COUNT(*) FROM files.stored_file WHERE owner_id = :ownerId")
            .param("ownerId", ownerId)
            .query(Long.class)
            .single();
    }

    @Override
    public void deleteById(UUID id) {
        jdbcClient.sql("DELETE FROM files.stored_file WHERE id = :id")
            .param("id", id)
            .update();
    }

    private StoredFile mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new StoredFile(
            rs.getObject("id", UUID.class),
            rs.getObject("owner_id", UUID.class),
            rs.getString("storage_key"),
            rs.getString("original_filename"),
            rs.getString("content_type"),
            rs.getLong("byte_size"),
            rs.getString("sha256"),
            rs.getTimestamp("created_at").toInstant());
    }
}
