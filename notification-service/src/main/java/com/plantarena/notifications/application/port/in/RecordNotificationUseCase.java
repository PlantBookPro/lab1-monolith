package com.plantarena.notifications.application.port.in;

import com.plantarena.notifications.application.NotificationResult;
import com.plantarena.notifications.domain.NotificationType;
import java.util.UUID;

public interface RecordNotificationUseCase {

    NotificationResult record(UUID userId, NotificationType type, String title, String message,
                                UUID referenceId, String referenceType, UUID eventId);
}
