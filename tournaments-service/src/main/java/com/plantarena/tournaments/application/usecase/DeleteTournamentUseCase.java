package com.plantarena.tournaments.application.usecase;

import com.plantarena.shared.security.CurrentActor;
import java.util.UUID;


public interface DeleteTournamentUseCase {

    void delete(CurrentActor actor, UUID tournamentId);
}
