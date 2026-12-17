package com.plantarena.geo.infrastructure.persistence;

import java.util.UUID;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

interface ClusterSnapshotRowRepository extends ReactiveCrudRepository<ClusterSnapshotRow, UUID> {

    Flux<ClusterSnapshotRow> findByEpochIdOrderByClusterKeyAsc(UUID epochId);
}
