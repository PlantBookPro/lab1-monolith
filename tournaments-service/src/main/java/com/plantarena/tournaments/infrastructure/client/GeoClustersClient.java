package com.plantarena.tournaments.infrastructure.client;

import com.plantarena.tournaments.infrastructure.client.fallback.GeoClustersClientFallbackFactory;
import java.util.List;
import java.util.UUID;
import reactivefeign.spring.config.ReactiveFeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import reactor.core.publisher.Flux;

@ReactiveFeignClient(name = "geo-service", fallbackFactory = GeoClustersClientFallbackFactory.class)
public interface GeoClustersClient {

    @PostMapping("/internal/clusters/assignments")
    Flux<AssignedClusterView> assign(@RequestBody AssignmentRequest request);

    record AssignmentRequest(UUID epochId, List<MemberView> members) {}

    record MemberView(UUID entryId, UUID userId, double latitude, double longitude, long locationVersion) {}

    record AssignedClusterView(UUID snapshotId, String clusterKey, List<UUID> entryIds) {}
}
