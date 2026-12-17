package com.plantarena.files.application.port.in;

import com.plantarena.shared.security.CurrentActor;
import java.util.UUID;

public interface DeleteFileUseCase {

    void delete(CurrentActor actor, UUID fileId);
}
