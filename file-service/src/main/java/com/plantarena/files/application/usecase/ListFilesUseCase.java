package com.plantarena.files.application.usecase;

import com.plantarena.files.application.dto.FileResult;
import com.plantarena.shared.security.CurrentActor;
import java.util.List;

public interface ListFilesUseCase {

    FileListResult list(CurrentActor actor, int page, int size);

    record FileListResult(List<FileResult> items, long total) {
    }
}
