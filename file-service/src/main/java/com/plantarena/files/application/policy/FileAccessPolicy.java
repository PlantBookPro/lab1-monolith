package com.plantarena.files.application.policy;

import com.plantarena.files.domain.FileNotFoundException;
import com.plantarena.shared.security.AccessDeniedException;
import com.plantarena.shared.security.AppRole;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.security.NotIdentifiedException;
import java.util.UUID;

public final class FileAccessPolicy {

    private FileAccessPolicy() {
    }

    public static void requireAuthenticated(CurrentActor actor) {
        if (actor == null || actor.isGuest()) {
            throw new NotIdentifiedException(
                "Операция с файлами доступна только аутентифицированным пользователям");
        }
    }

    public static void requireViewer(CurrentActor actor, UUID ownerId) {
        requireAuthenticated(actor);
        if (!actor.userId().equals(ownerId) && !actor.hasRole(AppRole.ADMIN)) {
            throw new FileNotFoundException("Файл не найден");
        }
    }

    public static void requireDeleter(CurrentActor actor, UUID ownerId) {
        requireAuthenticated(actor);
        if (!actor.userId().equals(ownerId) && !actor.hasRole(AppRole.ADMIN)) {
            throw new AccessDeniedException("Удалить файл может только владелец или администратор");
        }
    }
}
