package com.plantarena.feed.infrastructure.client.fallback;

import com.plantarena.feed.infrastructure.client.TournamentsDirectoryClient;
import com.plantarena.feed.application.DependencyUnavailableException;
import java.util.UUID;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
public class TournamentsDirectoryClientFallback implements TournamentsDirectoryClient {

    @Override
    public Flux<UUID> votedEntryIds(String subjectKey) {
        return Flux.error(new DependencyUnavailableException("tournaments-service", null));
    }

    @Override
    public Flux<UUID> participatedTournamentIds(UUID userId) {
        return Flux.error(new DependencyUnavailableException("tournaments-service", null));
    }

    @Override
    public Mono<ActiveSessionResponse> activeSession(String rawToken) {
        return Mono.error(new DependencyUnavailableException("tournaments-service", null));
    }
}
