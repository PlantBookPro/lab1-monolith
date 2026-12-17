package com.plantarena.files.application.usecase;

import com.plantarena.files.application.dto.FileResult;
import com.plantarena.shared.security.CurrentActor;
import java.util.UUID;

public interface GetFileMetadataUseCase {

    FileResult get(CurrentActor actor, UUID fileId);
}
