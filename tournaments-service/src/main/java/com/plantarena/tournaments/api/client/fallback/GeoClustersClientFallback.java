package com.plantarena.tournaments.api.client.fallback;

import com.plantarena.tournaments.api.client.GeoClustersClient;
import com.plantarena.tournaments.application.DependencyUnavailableException;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

@Component
public class GeoClustersClientFallback implements GeoClustersClient {

    @Override
    public Flux<AssignedClusterView> assign(AssignmentRequest request) {
        return Flux.error(new DependencyUnavailableException("geo-service", null));
    }
}
