package com.plantarena.files.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StoredFileRepository {

    StoredFile save(StoredFile file);

    Optional<StoredFile> findById(UUID id);

    List<StoredFile> findByOwner(UUID ownerId, int offset, int limit);

    long countByOwner(UUID ownerId);

    void deleteById(UUID id);
}
