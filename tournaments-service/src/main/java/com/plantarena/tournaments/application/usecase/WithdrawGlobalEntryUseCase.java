package com.plantarena.tournaments.application.usecase;

import com.plantarena.shared.security.CurrentActor;
import java.util.UUID;


public interface WithdrawGlobalEntryUseCase {

    void withdraw(CurrentActor actor, UUID entryId);
}
