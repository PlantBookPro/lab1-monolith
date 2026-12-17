package com.plantarena.files.infrastructure.storage;

import com.plantarena.files.application.gateway.ObjectStorage;
import com.plantarena.files.domain.FileNotFoundException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "plantarena.files.storage.mode", havingValue = "local", matchIfMissing = true)
public class LocalObjectStorage implements ObjectStorage {

    private final Path root;

    public LocalObjectStorage(@Value("${plantarena.files.storage.root:./storage/files}") String root) {
        this.root = Path.of(root).toAbsolutePath().normalize();
    }

    @Override
    public String save(byte[] content, String extension) {
        String safeExt = (extension == null || extension.isBlank())
            ? "bin" : extension.replaceAll("[^A-Za-z0-9]", "");
        if (safeExt.isEmpty()) {
            safeExt = "bin";
        }
        String storageKey = UUID.randomUUID() + "." + safeExt;
        try {
            Files.createDirectories(root);
            Files.write(resolveSafe(storageKey), content,
                StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            return storageKey;
        } catch (IOException e) {
            throw new UncheckedIOException("Не удалось сохранить файл в хранилище", e);
        }
    }

    @Override
    public byte[] read(String storageKey) {
        Path target = resolveSafe(storageKey);
        if (!Files.exists(target)) {
            throw new FileNotFoundException("Файл не найден в хранилище: " + storageKey);
        }
        try {
            return Files.readAllBytes(target);
        } catch (IOException e) {
            throw new UncheckedIOException("Не удалось прочитать файл из хранилища: " + storageKey, e);
        }
    }

    @Override
    public void delete(String storageKey) {
        try {
            Files.deleteIfExists(resolveSafe(storageKey));
        } catch (IOException e) {
            throw new UncheckedIOException("Не удалось удалить файл из хранилища", e);
        }
    }

    private Path resolveSafe(String storageKey) {
        Path resolved = root.resolve(storageKey).normalize();
        if (!resolved.startsWith(root) || resolved.equals(root)) {
            throw new IllegalArgumentException("Недопустимый ключ хранилища");
        }
        return resolved;
    }
}
