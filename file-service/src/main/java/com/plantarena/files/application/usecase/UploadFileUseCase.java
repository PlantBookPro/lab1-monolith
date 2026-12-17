package com.plantarena.files.application.usecase;

import com.plantarena.files.application.dto.FileResult;
import com.plantarena.shared.security.CurrentActor;

public interface UploadFileUseCase {

    FileResult upload(CurrentActor actor, String originalFilename, String contentType, byte[] content);
}
