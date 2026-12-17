package com.plantarena.media.infrastructure.storage;

import com.plantarena.media.infrastructure.client.FileServiceClient;
import com.plantarena.media.application.gateway.FileStorage;
import com.plantarena.media.domain.ImageFormat;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "plantarena.media.storage.mode", havingValue = "remote")
@RequiredArgsConstructor
public class RemoteFileServiceStorage implements FileStorage {

    private final FileServiceClient fileServiceClient;

    @Override
    public String save(byte[] content, ImageFormat format) {
        return fileServiceClient.store(content, format.extension()).storageKey();
    }

    @Override
    public byte[] read(String storageKey) {
        return fileServiceClient.load(storageKey);
    }

    @Override
    public void delete(String storageKey) {
        fileServiceClient.delete(storageKey);
    }
}
