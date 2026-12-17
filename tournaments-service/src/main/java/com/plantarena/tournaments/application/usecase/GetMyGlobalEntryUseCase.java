package com.plantarena.tournaments.application.usecase;

import com.plantarena.shared.security.CurrentActor;
import com.plantarena.tournaments.application.usecase.SubmitGlobalEntryUseCase.GlobalEntryView;
import java.util.Optional;


public interface GetMyGlobalEntryUseCase {

    Optional<GlobalEntryView> findActive(CurrentActor actor);
}
