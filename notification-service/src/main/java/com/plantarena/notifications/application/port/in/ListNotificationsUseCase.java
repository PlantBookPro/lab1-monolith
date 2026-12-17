package com.plantarena.notifications.application.port.in;

import com.plantarena.notifications.application.NotificationResult;
import com.plantarena.shared.security.CurrentActor;
import java.util.List;

public interface ListNotificationsUseCase {

    NotificationListResult list(CurrentActor actor, boolean unreadOnly, int page, int size);

    record NotificationListResult(List<NotificationResult> items, long total) {
    }
}
