package com.plantarena.plants.application.usecase;

import com.plantarena.plants.api.PlantData;
import com.plantarena.plants.api.PlantDirectory;
import com.plantarena.plants.api.PlantLifeStatus;
import com.plantarena.plants.api.PlantModerationStatus;
import com.plantarena.plants.application.gateway.PlantRepository;
import com.plantarena.shared.transaction.TransactionExecutor;
import java.util.Optional;
import java.util.UUID;

public class PlantDirectoryFacade implements PlantDirectory {

    private final PlantRepository plants;
    private final TransactionExecutor tx;

    public PlantDirectoryFacade(PlantRepository plants) {
        this(plants, TransactionExecutor.direct());
    }

    public PlantDirectoryFacade(PlantRepository plants, TransactionExecutor tx) {
        this.plants = plants;
        this.tx = tx;
    }

    @Override
    public Optional<PlantData> findById(UUID plantId) {
        return tx.executeReadOnly(() -> plants.findById(plantId)
            .map(plant -> new PlantData(plant.id(), plant.ownerId(), plant.assetId(),
                plant.title(),
                PlantModerationStatus.valueOf(plant.moderationStatus().name()),
                PlantLifeStatus.valueOf(plant.lifeStatus().name()),
                plant.createdAt(), plant.diedAt(), plant.archivedAt())));
    }
}
