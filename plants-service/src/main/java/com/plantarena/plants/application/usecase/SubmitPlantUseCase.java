package com.plantarena.plants.application.usecase;

import com.plantarena.plants.api.PlantData;
import com.plantarena.shared.security.CurrentActor;
import java.util.UUID;


public interface SubmitPlantUseCase {

    PlantData submit(CurrentActor actor, SubmitPlantCommand command);

    record SubmitPlantCommand(UUID assetId, String title) {
    }
}
