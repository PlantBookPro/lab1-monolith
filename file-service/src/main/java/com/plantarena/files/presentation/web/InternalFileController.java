package com.plantarena.files.presentation.web;

import com.plantarena.files.application.usecase.InternalStorageUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/storage/files")
@RequiredArgsConstructor
public class InternalFileController {

    private final InternalStorageUseCase internalStorage;

    @PostMapping(consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public StoredObjectResponse store(
            @RequestBody byte[] content,
            @RequestParam(value = "extension", defaultValue = "bin") String extension) {
        InternalStorageUseCase.StoredObject stored = internalStorage.storeRaw(content, extension);
        return new StoredObjectResponse(stored.storageKey(), stored.byteSize(), stored.sha256());
    }

    @GetMapping("/{storageKey}/content")
    public ResponseEntity<byte[]> load(@PathVariable String storageKey) {
        byte[] bytes = internalStorage.loadByKey(storageKey);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .contentLength(bytes.length)
            .body(bytes);
    }

    @DeleteMapping("/{storageKey}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String storageKey) {
        internalStorage.deleteByKey(storageKey);
    }

    public record StoredObjectResponse(String storageKey, long byteSize, String sha256) {
    }
}
