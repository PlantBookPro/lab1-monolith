package com.plantarena.moderation.application.usecase;

import com.plantarena.moderation.application.gateway.ModerationJobRepository;
import com.plantarena.moderation.application.gateway.PlantClassifier;
import com.plantarena.moderation.application.gateway.PlantModerationGateway;
import com.plantarena.moderation.domain.ModerationJob;
import com.plantarena.moderation.domain.ModerationReasonCode;
import com.plantarena.shared.transaction.TransactionExecutor;
import java.time.Clock;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ApplyModerationResultService {

    private final ModerationJobRepository jobs;
    private final PlantModerationGateway plantModeration;
    private final TransactionExecutor tx;
    private final Clock clock;

    public void apply(ModerationJob job, PlantClassifier.Classification result) {
        tx.run(() -> {
            boolean plant = result.plant();
            plantModeration.recordDecision(job.plantId(),
                plant ? PlantModerationGateway.Decision.APPROVED : PlantModerationGateway.Decision.REJECTED,
                plant ? ModerationReasonCode.PLANT_DETECTED.name() : ModerationReasonCode.NOT_A_PLANT.name());
            job.succeed(result.modelVersion(), result.confidence(),
                plant ? ModerationReasonCode.PLANT_DETECTED : ModerationReasonCode.NOT_A_PLANT,
                clock.instant());
            jobs.save(job);
        });
    }

    public void completeStale(ModerationJob job) {
        tx.run(() -> {
            job.completeStale(clock.instant());
            jobs.save(job);
        });
    }
}
