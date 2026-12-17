package com.plantarena.files.application.usecase;

import com.plantarena.shared.security.CurrentActor;
import java.util.UUID;

public interface DeleteFileUseCase {

    void delete(CurrentActor actor, UUID fileId);
}
