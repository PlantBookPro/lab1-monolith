package com.plantarena.files;

import com.jayway.jsonpath.JsonPath;
import com.plantarena.support.AbstractIntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class FileApiIT extends AbstractIntegrationTest {

    private static final String DEMO_HEADER = "X-Demo-User-Id";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void upload_list_download_and_delete_file() throws Exception {
        UUID userId = UUID.randomUUID();
        byte[] bytes = "plant-arena-file-content".getBytes();

        String body = mockMvc.perform(multipart("/api/v1/storage/files")
                .file(new MockMultipartFile("file", "photo.txt", MediaType.TEXT_PLAIN_VALUE, bytes))
                .header(DEMO_HEADER, userId.toString()))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", containsString("/api/v1/storage/files/")))
            .andExpect(jsonPath("$.ownerId").value(userId.toString()))
            .andExpect(jsonPath("$.originalFilename").value("photo.txt"))
            .andReturn().getResponse().getContentAsString();

        String id = JsonPath.read(body, "$.id");

        mockMvc.perform(get("/api/v1/storage/files")
                .header(DEMO_HEADER, userId.toString()))
            .andExpect(status().isOk())
            .andExpect(header().string("X-Total-Count", "1"))
            .andExpect(jsonPath("$[0].id").value(id));

        byte[] downloaded = mockMvc.perform(get("/api/v1/storage/files/" + id)
                .header(DEMO_HEADER, userId.toString()))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsByteArray();
        assertThat(downloaded).isEqualTo(bytes);

        mockMvc.perform(delete("/api/v1/storage/files/" + id)
                .header(DEMO_HEADER, userId.toString()))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/storage/files/" + id)
                .header(DEMO_HEADER, userId.toString()))
            .andExpect(status().isNotFound());
    }

    @Test
    void internal_store_load_delete() throws Exception {
        byte[] raw = new byte[]{1, 2, 3, 4, 5};
        String body = mockMvc.perform(post("/internal/storage/files?extension=png")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .content(raw))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.storageKey").isNotEmpty())
            .andReturn().getResponse().getContentAsString();

        String storageKey = JsonPath.read(body, "$.storageKey");

        byte[] loaded = mockMvc.perform(get("/internal/storage/files/" + storageKey + "/content"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsByteArray();
        assertThat(loaded).isEqualTo(raw);

        mockMvc.perform(delete("/internal/storage/files/" + storageKey))
            .andExpect(status().isNoContent());
    }
}
