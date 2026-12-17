package com.plantarena.media.adapter.out.storage;

import com.plantarena.media.infrastructure.storage.RemoteFileServiceStorage;
import com.plantarena.media.infrastructure.client.FileServiceClient;
import com.plantarena.media.domain.ImageFormat;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RemoteFileServiceStorageTest {

    @Test
    void delegates_save_read_and_delete_to_file_service() {
        FileServiceClient client = Mockito.mock(FileServiceClient.class);
        RemoteFileServiceStorage storage = new RemoteFileServiceStorage(client);
        byte[] bytes = new byte[]{1, 2, 3};

        when(client.store(bytes, "png"))
            .thenReturn(new FileServiceClient.StoredObjectResponse("obj-1.png", 3, "abc"));
        when(client.load("obj-1.png")).thenReturn(bytes);

        String key = storage.save(bytes, ImageFormat.PNG);
        assertThat(key).isEqualTo("obj-1.png");
        assertThat(storage.read(key)).containsExactly(1, 2, 3);

        storage.delete(key);
        verify(client).delete("obj-1.png");
    }
}
