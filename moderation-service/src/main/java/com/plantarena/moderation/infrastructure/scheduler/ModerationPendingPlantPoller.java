package com.plantarena.moderation.infrastructure.scheduler;

import com.plantarena.moderation.infrastructure.client.PlantsDirectoryClient;
import com.plantarena.moderation.application.usecase.CreateModerationJobUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;


@Component
@ConditionalOnProperty(name = "plantarena.moderation.legacy-polling.enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class ModerationPendingPlantPoller {

    private final PlantsDirectoryClient plantsClient;
    private final CreateModerationJobUseCase createModerationJob;

    @Scheduled(fixedDelay = 5000)
    public void poll() {
        try {
            for (var plant : plantsClient.getPlantsByModerationStatus("PENDING", 50)) {
                createModerationJob.onPlantSubmitted(plant.plantId(), plant.assetId());
            }
        } catch (Exception e) {
            log.warn("Опрос PENDING-растений не удался: {}", e.getMessage());
        }
    }
}
