package com.plantarena.identity.application.usecase;

import com.plantarena.identity.application.UserResult;
import com.plantarena.shared.security.CurrentActor;


public interface MyProfileUseCase {

    UserResult me(CurrentActor actor);

    UserResult updateLocation(CurrentActor actor, double latitude, double longitude);
}
