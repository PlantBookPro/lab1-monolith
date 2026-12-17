package com.plantarena.tournaments.application.usecase;

import com.plantarena.shared.security.CurrentActor;
import com.plantarena.tournaments.api.TournamentData;
import java.util.UUID;


public interface GetTournamentUseCase {

    TournamentData get(CurrentActor actor, UUID tournamentId);
}
