package com.plantarena.moderation.application.gateway;

import java.util.UUID;


public interface PlantModerationGateway {

    void recordDecision(UUID plantId, Decision decision, String reason);

    enum Decision {
        APPROVED, REJECTED
    }
}
