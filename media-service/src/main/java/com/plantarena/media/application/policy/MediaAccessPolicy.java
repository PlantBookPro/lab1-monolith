package com.plantarena.media.application.policy;

import com.plantarena.media.application.MediaAssetNotFoundException;
import com.plantarena.shared.security.AccessDeniedException;
import com.plantarena.shared.security.AppRole;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.security.NotIdentifiedException;
import java.util.UUID;

public final class MediaAccessPolicy {

    private MediaAccessPolicy() {
    }

    public static void requireUploader(CurrentActor actor) {
        if (actor.isGuest()) {
            throw new NotIdentifiedException(
                "Загрузка файлов доступна только идентифицированным пользователям");
        }
    }

    public static void requireViewer(CurrentActor actor, UUID ownerId, boolean publiclyVisible) {
        if (actor.isGuest()) {
            throw new NotIdentifiedException(
                "Скачивание файлов доступно только идентифицированным пользователям");
        }
        if (!actor.userId().equals(ownerId) && !publiclyVisible) {
            throw new MediaAssetNotFoundException("Файл не найден");
        }
    }

    public static void requireDeleter(CurrentActor actor, UUID ownerId) {
        if (actor.isGuest()) {
            throw new NotIdentifiedException(
                "Удаление файлов доступно только идентифицированным пользователям");
        }
        if (!actor.userId().equals(ownerId) && !actor.hasRole(AppRole.ADMIN)) {
            throw new AccessDeniedException("Удалить файл может владелец или администратор");
        }
    }
}
