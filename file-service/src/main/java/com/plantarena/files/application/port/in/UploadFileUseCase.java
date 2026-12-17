package com.plantarena.files.application.port.in;

import com.plantarena.files.application.FileResult;
import com.plantarena.shared.security.CurrentActor;

public interface UploadFileUseCase {

    FileResult upload(CurrentActor actor, String originalFilename, String contentType, byte[] content);
}
