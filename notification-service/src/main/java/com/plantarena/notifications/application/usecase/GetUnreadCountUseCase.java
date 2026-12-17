package com.plantarena.notifications.application.usecase;

import com.plantarena.shared.security.CurrentActor;

public interface GetUnreadCountUseCase {

    long unreadCount(CurrentActor actor);
}
