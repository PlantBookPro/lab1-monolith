package com.plantarena.geo.application;

import com.plantarena.geo.api.ClusterAssignment;
import com.plantarena.geo.domain.ClusterMember;
import com.plantarena.geo.domain.ClusterSnapshot;
import com.plantarena.geo.domain.ClusterSnapshotRepository;
import com.plantarena.geo.domain.ClusteringPolicy;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class ClusterAssignmentService implements ClusterAssignment {

    private final ClusterSnapshotRepository repository;
    private final ClusteringPolicy clusteringPolicy;
    private final Clock clock;

    @Override
    public Flux<ClusterAssignment.AssignedCluster> assignClusters(UUID epochId,
                                                                  List<ClusterAssignment.Member> members) {
        List<ClusterMember> domainMembers = members.stream()
            .map(m -> new ClusterMember(m.entryId(), m.userId(), m.latitude(), m.longitude(),
                m.locationVersion()))
            .toList();
        return Mono.fromCallable(() -> clusteringPolicy.cluster(domainMembers))
            .flatMapMany(clusters -> toSnapshots(epochId, clusters)
                .concatMap(snapshot -> repository.save(snapshot)
                    .map(s -> new ClusterAssignment.AssignedCluster(
                        s.id(), s.clusterKey(),
                        s.members().stream()
                            .map(ClusterSnapshot.SnapshotMember::entryId)
                            .toList()))));
    }

    public Flux<ClusterSnapshot> findByEpoch(UUID epochId) {
        return repository.findByEpochId(epochId);
    }

    private Flux<ClusterSnapshot> toSnapshots(UUID epochId, Map<String, List<ClusterMember>> clusters) {
        return Flux.fromIterable(clusters.entrySet())
            .map(entry -> ClusterSnapshot.fix(epochId, entry.getKey(),
                clusteringPolicy.policyVersion(), entry.getValue(), clock.instant()));
    }
}
