package com.plantarena.media.application.usecase;

import com.plantarena.media.api.MediaAssetData;
import com.plantarena.media.api.MediaAssets;
import com.plantarena.media.api.MediaContent;
import com.plantarena.media.application.gateway.MediaAssetRepository;
import com.plantarena.media.application.gateway.FileStorage;
import com.plantarena.shared.transaction.TransactionExecutor;
import java.util.Optional;
import java.util.UUID;

public class MediaAssetsFacade implements MediaAssets {

    private final MediaAssetRepository repository;
    private final FileStorage fileStorage;
    private final TransactionExecutor tx;

    public MediaAssetsFacade(MediaAssetRepository repository, FileStorage fileStorage) {
        this(repository, fileStorage, TransactionExecutor.direct());
    }

    public MediaAssetsFacade(MediaAssetRepository repository, FileStorage fileStorage,
                             TransactionExecutor tx) {
        this.repository = repository;
        this.fileStorage = fileStorage;
        this.tx = tx;
    }

    @Override
    public Optional<MediaAssetData> findById(UUID assetId) {
        return tx.executeReadOnly(() -> repository.findById(assetId)
            .map(asset -> new MediaAssetData(asset.id(), asset.ownerId(),
                asset.fingerprint().value(), asset.fingerprint().version())));
    }

    @Override
    public Optional<MediaContent> loadContent(UUID assetId) {
        return tx.executeReadOnly(() -> repository.findById(assetId)
            .map(asset -> new MediaContent(fileStorage.read(asset.storageKey()),
                asset.format().mimeType())));
    }
}
