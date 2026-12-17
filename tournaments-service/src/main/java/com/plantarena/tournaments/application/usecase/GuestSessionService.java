package com.plantarena.tournaments.application.usecase;

import com.plantarena.tournaments.application.FixedWindowRateLimiter;
import com.plantarena.tournaments.application.GuestSessionsSettings;
import com.plantarena.tournaments.application.GuestTokens;
import com.plantarena.tournaments.application.RateLimitExceededException;
import com.plantarena.tournaments.application.gateway.AbuseSignals;
import com.plantarena.shared.transaction.TransactionExecutor;
import com.plantarena.tournaments.domain.GuestSession;
import com.plantarena.tournaments.application.gateway.GuestSessionRepository;
import java.time.Clock;
import java.util.UUID;

public class GuestSessionService implements CreateGuestSessionUseCase {

    private final GuestSessionRepository sessions;
    private final GuestSessionsSettings settings;
    private final FixedWindowRateLimiter rateLimiter;
    private final AbuseSignals abuseSignals;
    private final Clock clock;
    private final TransactionExecutor tx;

    public GuestSessionService(GuestSessionRepository sessions, GuestSessionsSettings settings,
                               FixedWindowRateLimiter rateLimiter, AbuseSignals abuseSignals,
                               Clock clock) {
        this(sessions, settings, rateLimiter, abuseSignals, clock, TransactionExecutor.direct());
    }

    public GuestSessionService(GuestSessionRepository sessions, GuestSessionsSettings settings,
                               FixedWindowRateLimiter rateLimiter, AbuseSignals abuseSignals,
                               Clock clock, TransactionExecutor tx) {
        this.sessions = sessions;
        this.settings = settings;
        this.rateLimiter = rateLimiter;
        this.abuseSignals = abuseSignals;
        this.clock = clock;
        this.tx = tx;
    }

    @Override
    public GuestSessionIssued issue(String clientIp) {
        return tx.execute(() -> {
            String ip = clientIp == null || clientIp.isBlank() ? "unknown" : clientIp;
            try {
                rateLimiter.check("guest-session:" + ip, settings.sessionCreationLimitPerMinute());
            } catch (RateLimitExceededException e) {
                abuseSignals.signal("guest-session-limit", "ip=" + ip);
                throw e;
            }
            String token = GuestTokens.newToken();
            GuestSession session = GuestSession.issue(UUID.randomUUID(),
                GuestTokens.sha256Hex(token), clock.instant(), settings.sessionTtl());
            sessions.save(session);
            return new GuestSessionIssued(token, session.expiresAt());
        });
    }
}
