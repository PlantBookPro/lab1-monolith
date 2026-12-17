package com.plantarena.notifications.application.usecase;

import com.plantarena.notifications.application.dto.NotificationResult;
import com.plantarena.shared.security.CurrentActor;
import java.util.List;

public interface ListNotificationsUseCase {

    NotificationListResult list(CurrentActor actor, boolean unreadOnly, int page, int size);

    record NotificationListResult(List<NotificationResult> items, long total) {
    }
}
