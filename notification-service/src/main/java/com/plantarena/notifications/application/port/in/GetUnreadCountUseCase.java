package com.plantarena.notifications.application.port.in;

import com.plantarena.shared.security.CurrentActor;

public interface GetUnreadCountUseCase {

    long unreadCount(CurrentActor actor);
}
