package com.plantarena.media.application.gateway;


import com.plantarena.media.domain.ImageFormat;
public interface FileStorage {

    String save(byte[] content, ImageFormat format);

    byte[] read(String storageKey);

    void delete(String storageKey);
}
