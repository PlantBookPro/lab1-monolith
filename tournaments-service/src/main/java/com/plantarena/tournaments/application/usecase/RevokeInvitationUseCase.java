package com.plantarena.tournaments.application.usecase;

import com.plantarena.shared.security.CurrentActor;
import java.util.UUID;


public interface RevokeInvitationUseCase {

    void revoke(CurrentActor actor, UUID tournamentId, UUID invitationId);
}
