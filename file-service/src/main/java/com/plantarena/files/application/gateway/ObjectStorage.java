package com.plantarena.files.application.gateway;

public interface ObjectStorage {

    String save(byte[] content, String extension);

    byte[] read(String storageKey);

    void delete(String storageKey);
}
