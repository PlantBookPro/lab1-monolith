package com.plantarena.files.application;

import com.plantarena.files.application.port.in.DeleteFileUseCase;
import com.plantarena.files.application.port.in.DownloadFileUseCase;
import com.plantarena.files.application.port.in.GetFileMetadataUseCase;
import com.plantarena.files.application.port.in.InternalStorageUseCase;
import com.plantarena.files.application.port.in.ListFilesUseCase;
import com.plantarena.files.application.port.in.UploadFileUseCase;
import com.plantarena.files.domain.EmptyFileException;
import com.plantarena.files.domain.FileNotFoundException;
import com.plantarena.files.domain.FileTooLargeException;
import com.plantarena.files.domain.ObjectStorage;
import com.plantarena.files.domain.StoredFile;
import com.plantarena.files.domain.StoredFileRepository;
import com.plantarena.shared.security.CurrentActor;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FileStorageService implements UploadFileUseCase, DownloadFileUseCase,
        GetFileMetadataUseCase, ListFilesUseCase, DeleteFileUseCase, InternalStorageUseCase {

    static final long MAX_BYTES = 20L * 1024 * 1024;

    private final StoredFileRepository repository;
    private final ObjectStorage objectStorage;
    private final FileAccessPolicy accessPolicy;
    private final Clock clock;

    @Override
    public FileResult upload(CurrentActor actor, String originalFilename, String contentType,
                             byte[] content) {
        accessPolicy.requireAuthenticated(actor);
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
            return FileResult.from(repository.save(stored));
        } catch (RuntimeException e) {
            objectStorage.delete(storageKey);
            throw e;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public DownloadedFile download(CurrentActor actor, UUID fileId) {
        StoredFile file = findOrThrow(fileId);
        accessPolicy.requireViewer(actor, file.ownerId());
        byte[] bytes = objectStorage.read(file.storageKey());
        return new DownloadedFile(file.id(), file.originalFilename(), file.contentType(), bytes);
    }

    @Override
    @Transactional(readOnly = true)
    public FileResult get(CurrentActor actor, UUID fileId) {
        StoredFile file = findOrThrow(fileId);
        accessPolicy.requireViewer(actor, file.ownerId());
        return FileResult.from(file);
    }

    @Override
    @Transactional(readOnly = true)
    public FileListResult list(CurrentActor actor, int page, int size) {
        accessPolicy.requireAuthenticated(actor);
        List<FileResult> items = repository.findByOwner(actor.userId(), page * size, size).stream()
            .map(FileResult::from)
            .toList();
        long total = repository.countByOwner(actor.userId());
        return new FileListResult(items, total);
    }

    @Override
    @Transactional
    public void delete(CurrentActor actor, UUID fileId) {
        StoredFile file = findOrThrow(fileId);
        accessPolicy.requireDeleter(actor, file.ownerId());
        repository.deleteById(file.id());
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
