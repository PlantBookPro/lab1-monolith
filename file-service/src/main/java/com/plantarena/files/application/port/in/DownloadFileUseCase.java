package com.plantarena.files.application.port.in;

import com.plantarena.shared.security.CurrentActor;
import java.util.UUID;

public interface DownloadFileUseCase {

    DownloadedFile download(CurrentActor actor, UUID fileId);

    record DownloadedFile(UUID id, String originalFilename, String contentType, byte[] content) {
    }
}
