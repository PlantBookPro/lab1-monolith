package com.plantarena.moderation.application.usecase;

import com.plantarena.moderation.application.gateway.ModerationJobRepository;
import com.plantarena.moderation.domain.ModerationJob;
import java.time.Clock;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CreateModerationJobService implements CreateModerationJobUseCase {

    private final ModerationJobRepository jobs;
    private final Clock clock;

    @Override
    public void onPlantSubmitted(UUID plantId, UUID assetId) {
        if (jobs.findLatestByPlantId(plantId).isPresent()) {
            return;
        }
        jobs.save(ModerationJob.create(plantId, assetId, clock.instant()));
    }
}
