package com.plantarena.geo.infrastructure.persistence;

import java.time.Instant;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Table;

@Table(name = "cluster_snapshot", schema = "geo")
public record ClusterSnapshotRow(
    @Id UUID id,
    UUID epochId,
    String clusterKey,
    String policyVersion,
    Instant createdAt) implements Persistable<UUID> {

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return true; // Снимок неизменяемый, UUID назначается до вставки.
    }
}
