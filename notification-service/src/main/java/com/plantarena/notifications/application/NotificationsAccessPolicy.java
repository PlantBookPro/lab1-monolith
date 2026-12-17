package com.plantarena.notifications.application;

import com.plantarena.shared.security.AccessDeniedException;
import com.plantarena.shared.security.AppRole;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.security.NotIdentifiedException;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class NotificationsAccessPolicy {

    public void requireIdentified(CurrentActor actor) {
        if (actor.isGuest()) {
            throw new NotIdentifiedException(
                "Уведомления доступны только аутентифицированным пользователям");
        }
    }

    public void requireOwnerOrAdmin(CurrentActor actor, UUID ownerId) {
        requireIdentified(actor);
        if (!actor.userId().equals(ownerId) && !actor.hasRole(AppRole.ADMIN)) {
            throw new AccessDeniedException("Доступ к чужому уведомлению запрещён");
        }
    }
}
