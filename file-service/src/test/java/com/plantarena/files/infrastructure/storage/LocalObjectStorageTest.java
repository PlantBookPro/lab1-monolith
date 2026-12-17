package com.plantarena.files.infrastructure.storage;

import com.plantarena.files.domain.FileNotFoundException;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalObjectStorageTest {

    @TempDir
    Path tempDir;

    @Test
    void save_read_delete_and_reject_traversal() {
        LocalObjectStorage storage = new LocalObjectStorage(tempDir.toString());
        String key = storage.save("payload".getBytes(), "txt");

        assertThat(storage.read(key)).isEqualTo("payload".getBytes());
        storage.delete(key);
        assertThatThrownBy(() -> storage.read(key)).isInstanceOf(FileNotFoundException.class);
        assertThatThrownBy(() -> storage.read("../etc/passwd")).isInstanceOf(IllegalArgumentException.class);
    }
}
