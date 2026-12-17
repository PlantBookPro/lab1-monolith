package com.plantarena.tournaments.application.gateway;

import com.plantarena.tournaments.domain.GuestSession;
import java.util.Optional;
import java.util.UUID;


public interface GuestSessionRepository {

    GuestSession save(GuestSession session);

    
    Optional<GuestSession> findByTokenHash(String tokenHash);
}
