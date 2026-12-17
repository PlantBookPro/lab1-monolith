package com.plantarena.files.application.usecase;

public interface InternalStorageUseCase {

    StoredObject storeRaw(byte[] content, String extension);

    byte[] loadByKey(String storageKey);

    void deleteByKey(String storageKey);

    record StoredObject(String storageKey, long byteSize, String sha256) {
    }
}
