package com.plantarena.tournaments.application.usecase;

import com.plantarena.shared.security.CurrentActor;
import com.plantarena.tournaments.api.TournamentData;
import java.util.UUID;


public interface OpenRegistrationUseCase {

    TournamentData openRegistration(CurrentActor actor, UUID tournamentId);
}
