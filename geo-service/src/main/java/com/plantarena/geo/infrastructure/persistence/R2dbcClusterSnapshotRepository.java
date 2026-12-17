package com.plantarena.geo.infrastructure.persistence;

import com.plantarena.geo.domain.ClusterSnapshot;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.data.relational.core.mapping.Table;
import org.springframework.data.relational.core.query.Criteria;
import org.springframework.data.relational.core.query.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
@RequiredArgsConstructor
public class R2dbcClusterSnapshotRepository implements com.plantarena.geo.application.gateway.ClusterSnapshotRepository {

    private final ClusterSnapshotRowRepository snapshotRows;
    private final R2dbcEntityTemplate entityTemplate;

    @Override
    @Transactional
    public Mono<ClusterSnapshot> save(ClusterSnapshot snapshot) {
        return snapshotRows.save(new ClusterSnapshotRow(snapshot.id(), snapshot.epochId(),
                snapshot.clusterKey(), snapshot.policyVersion(), snapshot.createdAt()))
            .then(insertMembers(snapshot))
            .thenReturn(snapshot);
    }

    @Override
    public Flux<ClusterSnapshot> findByEpochId(UUID epochId) {
        return snapshotRows.findByEpochIdOrderByClusterKeyAsc(epochId)
            .flatMapSequential(this::loadWithMembers);
    }

    @Override
    public Mono<ClusterSnapshot> findById(UUID id) {
        return snapshotRows.findById(id).flatMap(this::loadWithMembers);
    }

    private Mono<Void> insertMembers(ClusterSnapshot snapshot) {
        return Flux.fromIterable(snapshot.members())
            .concatMap(member -> entityTemplate.insert(new ClusterMemberRow(
                snapshot.id(), member.userId(), member.entryId(), member.locationVersion())))
            .then();
    }

    private Mono<ClusterSnapshot> loadWithMembers(ClusterSnapshotRow row) {
        Query query = Query.query(Criteria.where("snapshotId").is(row.id()))
            .sort(Sort.by("entryId"));
        return entityTemplate.select(query, ClusterMemberRow.class)
            .map(member -> new ClusterSnapshot.SnapshotMember(
                member.userId(), member.entryId(), member.locationVersion()))
            .collectList()
            .map(members -> ClusterSnapshot.restore(row.id(), row.epochId(), row.clusterKey(),
                row.policyVersion(), members, row.createdAt()));
    }

    @Table(name = "cluster_member", schema = "geo")
    private record ClusterMemberRow(UUID snapshotId, UUID userId, UUID entryId, long locationVersion) {}
}
