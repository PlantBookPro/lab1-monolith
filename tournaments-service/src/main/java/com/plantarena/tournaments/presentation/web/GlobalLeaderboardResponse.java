package com.plantarena.tournaments.presentation.web;

import java.time.Instant;
import java.util.List;
import java.util.UUID;


public record GlobalLeaderboardResponse(String scope, UUID windowId, Instant closesAt,
                                        Instant asOf, List<Item> items) {

    record Item(UUID entryId, UUID userId, long score) {
    }
}
