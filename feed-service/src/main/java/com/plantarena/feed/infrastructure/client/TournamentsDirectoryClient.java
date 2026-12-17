package com.plantarena.feed.infrastructure.client;

import com.plantarena.feed.infrastructure.client.fallback.TournamentsDirectoryClientFallbackFactory;
import java.util.UUID;
import reactivefeign.spring.config.ReactiveFeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@ReactiveFeignClient(name = "tournaments-service", fallbackFactory = TournamentsDirectoryClientFallbackFactory.class)
public interface TournamentsDirectoryClient {

    @GetMapping("/internal/feed/voted-entry-ids")
    Flux<UUID> votedEntryIds(@RequestParam("subjectKey") String subjectKey);

    @GetMapping("/internal/feed/participated-tournament-ids")
    Flux<UUID> participatedTournamentIds(@RequestParam("userId") UUID userId);

    @GetMapping("/internal/guest-sessions/active")
    Mono<ActiveSessionResponse> activeSession(@RequestParam("token") String rawToken);

    record ActiveSessionResponse(UUID sessionId) {}
}
