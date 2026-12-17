package com.plantarena.tournaments.application.usecase;

import java.time.Instant;


public interface CreateGuestSessionUseCase {

    GuestSessionIssued issue(String clientIp);

    record GuestSessionIssued(String token, Instant expiresAt) {
    }
}
