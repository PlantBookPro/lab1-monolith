package com.plantarena.notifications.application.usecase;

import com.plantarena.notifications.application.dto.NotificationResult;
import com.plantarena.shared.security.CurrentActor;
import java.util.UUID;

public interface MarkNotificationReadUseCase {

    NotificationResult markRead(CurrentActor actor, UUID notificationId);

    void markAllRead(CurrentActor actor);
}
