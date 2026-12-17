package com.plantarena.files.domain;

public interface ObjectStorage {

    String save(byte[] content, String extension);

    byte[] read(String storageKey);

    void delete(String storageKey);
}
