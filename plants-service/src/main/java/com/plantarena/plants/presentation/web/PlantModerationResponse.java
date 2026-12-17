package com.plantarena.plants.presentation.web;

import com.plantarena.plants.api.PlantModerationStatus;
import com.plantarena.plants.application.usecase.GetPlantModerationUseCase;


public record PlantModerationResponse(PlantModerationStatus moderationStatus, String reason,
                                      boolean retryUploadAllowed) {

    public static PlantModerationResponse from(GetPlantModerationUseCase.ModerationStatusResult result) {
        return new PlantModerationResponse(result.moderationStatus(), result.reason(),
            result.retryUploadAllowed());
    }
}
