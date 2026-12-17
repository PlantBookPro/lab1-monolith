package com.plantarena.tournaments.application.usecase;

import java.util.UUID;


public interface OnPlantModerationDecidedUseCase {

    void onPlantModerationDecided(UUID plantId, String decision);
}
