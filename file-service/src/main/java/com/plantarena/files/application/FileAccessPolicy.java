package com.plantarena.files.application;

import com.plantarena.files.domain.FileNotFoundException;
import com.plantarena.shared.security.AccessDeniedException;
import com.plantarena.shared.security.AppRole;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.security.NotIdentifiedException;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class FileAccessPolicy {

    public void requireAuthenticated(CurrentActor actor) {
        if (actor.isGuest()) {
            throw new NotIdentifiedException("Операция с файлами доступна только аутентифицированным пользователям");
        }
    }

    public void requireViewer(CurrentActor actor, UUID ownerId) {
        requireAuthenticated(actor);
        if (!actor.userId().equals(ownerId) && !actor.hasRole(AppRole.ADMIN)) {
            throw new FileNotFoundException("Файл не найден");
        }
    }

    public void requireDeleter(CurrentActor actor, UUID ownerId) {
        requireAuthenticated(actor);
        if (!actor.userId().equals(ownerId) && !actor.hasRole(AppRole.ADMIN)) {
            throw new AccessDeniedException("Удалить файл может только владелец или администратор");
        }
    }
}
