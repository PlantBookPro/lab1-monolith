package com.plantarena.media.infrastructure.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "file-service")
public interface FileServiceClient {

    @PostMapping(value = "/internal/storage/files", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    StoredObjectResponse store(@RequestBody byte[] content, @RequestParam("extension") String extension);

    @GetMapping("/internal/storage/files/{storageKey}/content")
    byte[] load(@PathVariable("storageKey") String storageKey);

    @DeleteMapping("/internal/storage/files/{storageKey}")
    void delete(@PathVariable("storageKey") String storageKey);

    record StoredObjectResponse(String storageKey, long byteSize, String sha256) {
    }
}
