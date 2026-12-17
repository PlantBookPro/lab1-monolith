package com.plantarena.files.application;

import com.plantarena.files.application.dto.FileResult;
import com.plantarena.files.application.gateway.ObjectStorage;
import com.plantarena.files.application.gateway.StoredFileRepository;
import com.plantarena.files.application.usecase.FileStorageService;
import com.plantarena.files.domain.EmptyFileException;
import com.plantarena.files.domain.FileNotFoundException;
import com.plantarena.files.domain.FileTooLargeException;
import com.plantarena.files.domain.StoredFile;
import com.plantarena.shared.security.AccessDeniedException;
import com.plantarena.shared.security.AppRole;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.security.NotIdentifiedException;
import com.plantarena.shared.transaction.TransactionExecutor;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileStorageServiceTest {

    private static final Instant NOW = Instant.parse("2026-10-01T10:00:00Z");

    private final InMemoryFileRepo repo = new InMemoryFileRepo();
    private final InMemoryObjectStorage storage = new InMemoryObjectStorage();
    private final FileStorageService service = new FileStorageService(
        repo, storage, TransactionExecutor.direct(), Clock.fixed(NOW, ZoneOffset.UTC));

    private final CurrentActor alice = CurrentActor.identified(UUID.randomUUID(), EnumSet.of(AppRole.USER));
    private final CurrentActor bob = CurrentActor.identified(UUID.randomUUID(), EnumSet.of(AppRole.USER));
    private final CurrentActor admin = CurrentActor.identified(UUID.randomUUID(), EnumSet.of(AppRole.USER, AppRole.ADMIN));

    @Test
    void upload_and_download_own_file() {
        byte[] data = "hello plant".getBytes();
        FileResult uploaded = service.upload(alice, "notes.txt", "text/plain", data);

        assertThat(uploaded.ownerId()).isEqualTo(alice.userId());
        assertThat(uploaded.byteSize()).isEqualTo(data.length);
        assertThat(uploaded.sha256()).hasSize(64);

        var downloaded = service.download(alice, uploaded.id());
        assertThat(downloaded.content()).isEqualTo(data);
        assertThat(downloaded.originalFilename()).isEqualTo("notes.txt");
    }

    @Test
    void guest_cannot_upload() {
        assertThatThrownBy(() -> service.upload(CurrentActor.guest(), "a.txt", "text/plain", new byte[]{1}))
            .isInstanceOf(NotIdentifiedException.class);
    }

    @Test
    void empty_and_oversized_files_rejected() {
        assertThatThrownBy(() -> service.upload(alice, "empty.txt", "text/plain", new byte[0]))
            .isInstanceOf(EmptyFileException.class);
        byte[] oversized = new byte[(int) FileStorageService.MAX_BYTES + 1];
        assertThatThrownBy(() -> service.upload(alice, "big.bin", "application/octet-stream", oversized))
            .isInstanceOf(FileTooLargeException.class);
    }

    @Test
    void foreign_file_hidden_from_other_user_but_admin_can_delete() {
        FileResult uploaded = service.upload(alice, "secret.png", "image/png", new byte[]{1, 2, 3});

        assertThatThrownBy(() -> service.download(bob, uploaded.id()))
            .isInstanceOf(FileNotFoundException.class);
        assertThatThrownBy(() -> service.delete(bob, uploaded.id()))
            .isInstanceOf(AccessDeniedException.class);

        service.delete(admin, uploaded.id());
        assertThat(repo.findById(uploaded.id())).isEmpty();
        assertThat(storage.objects).isEmpty();
    }

    @Test
    void internal_store_load_delete() {
        var stored = service.storeRaw(new byte[]{10, 20, 30}, "png");
        assertThat(service.loadByKey(stored.storageKey())).containsExactly(10, 20, 30);
        service.deleteByKey(stored.storageKey());
        assertThat(storage.objects).isEmpty();
    }

    private static final class InMemoryFileRepo implements StoredFileRepository {
        final Map<UUID, StoredFile> store = new HashMap<>();

        @Override
        public StoredFile save(StoredFile file) {
            store.put(file.id(), file);
            return file;
        }

        @Override
        public Optional<StoredFile> findById(UUID id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public List<StoredFile> findByOwner(UUID ownerId, int offset, int limit) {
            return store.values().stream()
                .filter(f -> f.ownerId().equals(ownerId))
                .sorted(Comparator.comparing(StoredFile::createdAt).reversed())
                .skip(offset).limit(limit).toList();
        }

        @Override
        public long countByOwner(UUID ownerId) {
            return store.values().stream().filter(f -> f.ownerId().equals(ownerId)).count();
        }

        @Override
        public void deleteById(UUID id) {
            store.remove(id);
        }
    }

    private static final class InMemoryObjectStorage implements ObjectStorage {
        final Map<String, byte[]> objects = new HashMap<>();

        @Override
        public String save(byte[] content, String extension) {
            String key = UUID.randomUUID() + "." + extension;
            objects.put(key, content);
            return key;
        }

        @Override
        public byte[] read(String storageKey) {
            byte[] data = objects.get(storageKey);
            if (data == null) {
                throw new FileNotFoundException("Not found: " + storageKey);
            }
            return data;
        }

        @Override
        public void delete(String storageKey) {
            objects.remove(storageKey);
        }
    }
}
