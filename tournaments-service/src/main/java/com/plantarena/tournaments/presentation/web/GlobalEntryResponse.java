package com.plantarena.tournaments.presentation.web;

import com.plantarena.tournaments.application.usecase.SubmitGlobalEntryUseCase;
import java.time.Instant;
import java.util.UUID;


public record GlobalEntryResponse(UUID id, UUID plantId, String status, Instant joinedAt) {

    static GlobalEntryResponse from(SubmitGlobalEntryUseCase.GlobalEntryView view) {
        return new GlobalEntryResponse(view.id(), view.plantId(), view.status(),
            view.joinedAt());
    }
}
