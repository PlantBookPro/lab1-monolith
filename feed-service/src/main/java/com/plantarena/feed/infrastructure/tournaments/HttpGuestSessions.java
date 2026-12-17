package com.plantarena.feed.infrastructure.tournaments;

import com.plantarena.feed.infrastructure.client.TournamentsDirectoryClient;
import com.plantarena.feed.application.gateway.GuestSessions;
import feign.FeignException;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class HttpGuestSessions implements GuestSessions {

    private final TournamentsDirectoryClient tournamentsClient;

    @Override
    public Optional<UUID> activeSessionId(String rawToken) {
        try {
            return tournamentsClient.activeSession(rawToken)
                .map(TournamentsDirectoryClient.ActiveSessionResponse::sessionId)
                .blockOptional();
        } catch (FeignException.NotFound e) {
            return Optional.empty();
        }
    }
}
