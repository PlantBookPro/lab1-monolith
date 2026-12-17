package com.plantarena.files.application.port.in;

import com.plantarena.files.application.FileResult;
import com.plantarena.shared.security.CurrentActor;
import java.util.UUID;

public interface GetFileMetadataUseCase {

    FileResult get(CurrentActor actor, UUID fileId);
}
