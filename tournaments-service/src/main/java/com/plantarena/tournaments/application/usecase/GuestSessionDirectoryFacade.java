package com.plantarena.tournaments.application.usecase;

import com.plantarena.shared.transaction.TransactionExecutor;
import com.plantarena.tournaments.application.GuestTokens;
import com.plantarena.tournaments.api.GuestSessionDirectory;
import com.plantarena.tournaments.domain.GuestSession;
import com.plantarena.tournaments.application.gateway.GuestSessionRepository;
import java.time.Clock;
import java.util.Optional;
import java.util.UUID;

public class GuestSessionDirectoryFacade implements GuestSessionDirectory {

    private final GuestSessionRepository sessions;
    private final Clock clock;
    private final TransactionExecutor tx;

    public GuestSessionDirectoryFacade(GuestSessionRepository sessions, Clock clock) {
        this(sessions, clock, TransactionExecutor.direct());
    }

    public GuestSessionDirectoryFacade(GuestSessionRepository sessions, Clock clock,
                                       TransactionExecutor tx) {
        this.sessions = sessions;
        this.clock = clock;
        this.tx = tx;
    }

    @Override
    public Optional<UUID> activeSessionId(String rawToken) {
        return tx.executeReadOnly(() -> {
            if (rawToken == null || rawToken.isBlank()) {
                return Optional.empty();
            }
            return sessions.findByTokenHash(GuestTokens.sha256Hex(rawToken.trim()))
                .filter(session -> session.isActive(clock.instant()))
                .map(GuestSession::id);
        });
    }
}
