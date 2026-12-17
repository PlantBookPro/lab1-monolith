package com.plantarena.tournaments.presentation.web;

import java.time.Instant;


public record GuestSessionResponse(String token, Instant expiresAt) {
}
