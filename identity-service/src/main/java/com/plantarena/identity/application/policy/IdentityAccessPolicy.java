package com.plantarena.identity.application.policy;

import com.plantarena.shared.security.AccessDeniedException;
import com.plantarena.shared.security.AppRole;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.security.NotIdentifiedException;
import java.util.UUID;

public final class IdentityAccessPolicy {

    private IdentityAccessPolicy() {
    }

    public static void requireUserManagement(CurrentActor actor) {
        requireIdentified(actor);
        if (!actor.hasRole(AppRole.MODERATOR) && !actor.hasRole(AppRole.ADMIN)) {
            throw new AccessDeniedException(
                "Просмотр списка пользователей доступно модератору или администратору");
        }
    }

    public static void requireViewUser(CurrentActor actor, UUID targetUserId) {
        requireIdentified(actor);
        if (isSelf(actor, targetUserId) || actor.hasRole(AppRole.MODERATOR) || actor.hasRole(AppRole.ADMIN)) {
            return;
        }
        throw new AccessDeniedException(
            "Просмотр профиля доступен самому пользователю, модератору или администратору");
    }

    public static void requireEditProfile(CurrentActor actor, UUID targetUserId) {
        requireIdentified(actor);
        if (isSelf(actor, targetUserId) || actor.hasRole(AppRole.ADMIN)) {
            return;
        }
        throw new AccessDeniedException("Изменение профиля доступно владельцу или администратору");
    }

    public static void requireAdmin(CurrentActor actor) {
        requireIdentified(actor);
        if (!actor.hasRole(AppRole.ADMIN)) {
            throw new AccessDeniedException("Действие доступно только администратору");
        }
    }

    public static void requireIdentified(CurrentActor actor) {
        if (actor == null || actor.isGuest()) {
            throw new NotIdentifiedException(
                "Требуется идентифицированный пользователь");
        }
    }

    private static boolean isSelf(CurrentActor actor, UUID targetUserId) {
        return actor.userId() != null && actor.userId().equals(targetUserId);
    }
}
