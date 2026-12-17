package com.plantarena.tournaments.presentation.web;

import java.time.Instant;
import java.util.UUID;


public record GlobalClusterResponse(UUID clusterId, String clusterKey, UUID windowId,
                                    int memberCount, Instant closesAt) {
}
