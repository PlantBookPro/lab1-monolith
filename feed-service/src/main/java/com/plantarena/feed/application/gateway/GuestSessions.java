package com.plantarena.feed.application.gateway;

import java.util.Optional;
import java.util.UUID;


public interface GuestSessions {

    
    Optional<UUID> activeSessionId(String rawToken);
}
