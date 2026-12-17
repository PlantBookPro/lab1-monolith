package com.plantarena.notifications.application.policy;

import com.plantarena.shared.security.AccessDeniedException;
import com.plantarena.shared.security.AppRole;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.security.NotIdentifiedException;
import java.util.UUID;

public final class NotificationsAccessPolicy {

    private NotificationsAccessPolicy() {
    }

    public static void requireIdentified(CurrentActor actor) {
        if (actor == null || actor.isGuest()) {
            throw new NotIdentifiedException(
                "Уведомления доступны только аутентифицированным пользователям");
        }
    }

    public static void requireOwnerOrAdmin(CurrentActor actor, UUID ownerId) {
        requireIdentified(actor);
        if (!actor.userId().equals(ownerId) && !actor.hasRole(AppRole.ADMIN)) {
            throw new AccessDeniedException("Доступ к чужому уведомлению запрещён");
        }
    }
}
