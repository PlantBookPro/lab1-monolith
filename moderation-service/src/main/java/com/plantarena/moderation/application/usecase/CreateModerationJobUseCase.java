package com.plantarena.moderation.application.usecase;

import java.util.UUID;


public interface CreateModerationJobUseCase {

    void onPlantSubmitted(UUID plantId, UUID assetId);
}
