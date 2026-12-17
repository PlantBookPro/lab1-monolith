package com.plantarena.media.application.usecase;

import com.plantarena.shared.security.CurrentActor;
import java.util.UUID;


public interface DeleteMediaUseCase {

    void delete(CurrentActor actor, UUID assetId);
}
