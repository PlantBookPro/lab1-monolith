package com.plantarena.moderation.infrastructure.plants;

import com.plantarena.moderation.infrastructure.client.PlantsDirectoryClient;
import com.plantarena.moderation.application.DecisionConflictException;
import com.plantarena.moderation.application.gateway.PlantModerationGateway;
import feign.FeignException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;


@Component
@RequiredArgsConstructor
public class HttpPlantModerationGateway implements PlantModerationGateway {

    private final PlantsDirectoryClient plantsClient;

    @Override
    public void recordDecision(UUID plantId, Decision decision, String reason) {
        try {
            plantsClient.recordDecision(plantId,
                new PlantsDirectoryClient.DecisionRequest(decision.name(), reason));
        } catch (FeignException.Conflict e) {
            throw new DecisionConflictException(e.getMessage());
        }
    }
}
