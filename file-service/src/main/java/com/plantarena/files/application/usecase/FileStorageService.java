package com.plantarena.files.application.usecase;

import com.plantarena.files.application.dto.FileResult;
import com.plantarena.files.application.gateway.ObjectStorage;
import com.plantarena.files.application.gateway.StoredFileRepository;
import com.plantarena.files.application.policy.FileAccessPolicy;
import com.plantarena.files.domain.EmptyFileException;
import com.plantarena.files.domain.FileNotFoundException;
import com.plantarena.files.domain.FileTooLargeException;
import com.plantarena.files.domain.StoredFile;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.transaction.TransactionExecutor;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

public class FileStorageService implements UploadFileUseCase, DownloadFileUseCase,
        GetFileMetadataUseCase, ListFilesUseCase, DeleteFileUseCase, InternalStorageUseCase {

    public static final long MAX_BYTES = 20L * 1024 * 1024;

    private final StoredFileRepository repository;
    private final ObjectStorage objectStorage;
    private final TransactionExecutor tx;
    private final Clock clock;

    public FileStorageService(StoredFileRepository repository, ObjectStorage objectStorage,
                              TransactionExecutor tx, Clock clock) {
        this.repository = repository;
        this.objectStorage = objectStorage;
        this.tx = tx;
        this.clock = clock;
    }

    @Override
    public FileResult upload(CurrentActor actor, String originalFilename, String contentType,
                             byte[] content) {
        FileAccessPolicy.requireAuthenticated(actor);
        validateContent(content);
        String normalizedName = (originalFilename == null || originalFilename.isBlank())
            ? "file.bin" : originalFilename;
        String normalizedContentType = (contentType == null || contentType.isBlank())
            ? "application/octet-stream" : contentType;
        String extension = extractExtension(normalizedName);
        String sha256 = sha256Hex(content);
        String storageKey = objectStorage.save(content, extension);
        try {
            StoredFile stored = StoredFile.create(actor.userId(), storageKey, normalizedName,
                normalizedContentType, content.length, sha256, clock.instant());
            return FileResult.from(tx.execute(() -> repository.save(stored)));
        } catch (RuntimeException e) {
            objectStorage.delete(storageKey);
            throw e;
        }
    }

    @Override
    public DownloadedFile download(CurrentActor actor, UUID fileId) {
        StoredFile file = tx.executeReadOnly(() -> findOrThrow(fileId));
        FileAccessPolicy.requireViewer(actor, file.ownerId());
        byte[] bytes = objectStorage.read(file.storageKey());
        return new DownloadedFile(file.id(), file.originalFilename(), file.contentType(), bytes);
    }

    @Override
    public FileResult get(CurrentActor actor, UUID fileId) {
        StoredFile file = tx.executeReadOnly(() -> findOrThrow(fileId));
        FileAccessPolicy.requireViewer(actor, file.ownerId());
        return FileResult.from(file);
    }

    @Override
    public FileListResult list(CurrentActor actor, int page, int size) {
        FileAccessPolicy.requireAuthenticated(actor);
        return tx.executeReadOnly(() -> {
            List<FileResult> items = repository.findByOwner(actor.userId(), page * size, size).stream()
                .map(FileResult::from)
                .toList();
            long total = repository.countByOwner(actor.userId());
            return new FileListResult(items, total);
        });
    }

    @Override
    public void delete(CurrentActor actor, UUID fileId) {
        StoredFile file = tx.execute(() -> {
            StoredFile found = findOrThrow(fileId);
            FileAccessPolicy.requireDeleter(actor, found.ownerId());
            repository.deleteById(found.id());
            return found;
        });
        objectStorage.delete(file.storageKey());
    }

    @Override
    public StoredObject storeRaw(byte[] content, String extension) {
        validateContent(content);
        String ext = (extension == null || extension.isBlank()) ? "bin" : extension;
        String storageKey = objectStorage.save(content, ext);
        return new StoredObject(storageKey, content.length, sha256Hex(content));
    }

    @Override
    public byte[] loadByKey(String storageKey) {
        return objectStorage.read(storageKey);
    }

    @Override
    public void deleteByKey(String storageKey) {
        objectStorage.delete(storageKey);
    }

    private void validateContent(byte[] content) {
        if (content == null || content.length == 0) {
            throw new EmptyFileException("Файл не должен быть пустым");
        }
        if (content.length > MAX_BYTES) {
            throw new FileTooLargeException("Размер файла превышает 20 MiB: " + content.length);
        }
    }

    private StoredFile findOrThrow(UUID fileId) {
        return repository.findById(fileId)
            .orElseThrow(() -> new FileNotFoundException("Файл не найден: " + fileId));
    }

    private static String extractExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) {
            return "bin";
        }
        String ext = filename.substring(idx + 1).replaceAll("[^A-Za-z0-9]", "");
        return ext.isEmpty() ? "bin" : ext.toLowerCase();
    }

    private static String sha256Hex(byte[] content) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(content);
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 недоступен", e);
        }
    }
}
