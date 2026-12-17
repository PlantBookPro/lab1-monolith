package com.plantarena.notifications.application.port.in;

import com.plantarena.notifications.application.NotificationResult;
import com.plantarena.shared.security.CurrentActor;
import java.util.UUID;

public interface MarkNotificationReadUseCase {

    NotificationResult markRead(CurrentActor actor, UUID notificationId);

    void markAllRead(CurrentActor actor);
}
