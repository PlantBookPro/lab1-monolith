package com.plantarena.plants.application.usecase;

import com.plantarena.plants.application.usecase.QueryPendingPlantsUseCase.PendingPlant;
import com.plantarena.plants.domain.ModerationStatus;
import com.plantarena.plants.application.gateway.PlantRepository;
import com.plantarena.shared.transaction.TransactionExecutor;
import java.util.List;

public class PendingPlantsQueryService implements QueryPendingPlantsUseCase {

    private final PlantRepository plants;
    private final TransactionExecutor tx;

    public PendingPlantsQueryService(PlantRepository plants) {
        this(plants, TransactionExecutor.direct());
    }

    public PendingPlantsQueryService(PlantRepository plants, TransactionExecutor tx) {
        this.plants = plants;
        this.tx = tx;
    }

    @Override
    public List<PendingPlant> findPending(int limit) {
        return tx.executeReadOnly(() -> plants.findByModerationStatus(ModerationStatus.PENDING, limit).stream()
            .map(plant -> new PendingPlant(plant.id(), plant.assetId()))
            .toList());
    }
}
