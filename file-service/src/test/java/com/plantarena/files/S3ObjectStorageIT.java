package com.plantarena.files;

import com.jayway.jsonpath.JsonPath;
import com.plantarena.files.support.TestHeaderCurrentActorProvider;
import com.plantarena.support.PostgresSupport;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestHeaderCurrentActorProvider.class)
class S3ObjectStorageIT {

    private static final String DEMO_HEADER = "X-Demo-User-Id";

    private static final GenericContainer<?> MINIO = new GenericContainer<>("pgsty/minio:latest")
        .withEnv("MINIO_ROOT_USER", "minioadmin")
        .withEnv("MINIO_ROOT_PASSWORD", "minioadmin")
        .withCommand("server /data")
        .withExposedPorts(9000)
        .waitingFor(Wait.forHttp("/minio/health/live").forPort(9000));

    static {
        MINIO.start();
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        var postgres = PostgresSupport.postgres();
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("eureka.client.enabled", () -> "false");
        registry.add("spring.cloud.config.enabled", () -> "false");
        registry.add("plantarena.files.storage.mode", () -> "s3");
        registry.add("plantarena.files.storage.s3.endpoint",
            () -> "http://" + MINIO.getHost() + ":" + MINIO.getMappedPort(9000));
        registry.add("plantarena.files.storage.s3.access-key", () -> "minioadmin");
        registry.add("plantarena.files.storage.s3.secret-key", () -> "minioadmin");
        registry.add("plantarena.files.storage.s3.bucket", () -> "plant-arena-files-test");
        registry.add("plantarena.files.storage.s3.region", () -> "us-east-1");
    }

    @Autowired
    private MockMvc mockMvc;

    @Test
    void stores_loads_and_deletes_images_in_minio_s3() throws Exception {
        UUID userId = UUID.randomUUID();
        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 1, 2, 3, 4};

        // 1. Публичная загрузка через REST -> сохранение в S3
        String body = mockMvc.perform(multipart("/api/v1/storage/files")
                .file(new MockMultipartFile("file", "plant.png", MediaType.IMAGE_PNG_VALUE, pngBytes))
                .header(DEMO_HEADER, userId.toString()))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.originalFilename").value("plant.png"))
            .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(body, "$.id");

        byte[] downloaded = mockMvc.perform(get("/api/v1/storage/files/" + id)
                .header(DEMO_HEADER, userId.toString()))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsByteArray();
        assertThat(downloaded).isEqualTo(pngBytes);

        mockMvc.perform(delete("/api/v1/storage/files/" + id)
                .header(DEMO_HEADER, userId.toString()))
            .andExpect(status().isNoContent());

        // 2. Внутренний контракт (вызывается media-service при загрузке картинок растений) -> S3
        String internalBody = mockMvc.perform(post("/internal/storage/files?extension=png")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .content(pngBytes))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        String storageKey = JsonPath.read(internalBody, "$.storageKey");

        byte[] internalLoaded = mockMvc.perform(get("/internal/storage/files/" + storageKey + "/content"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsByteArray();
        assertThat(internalLoaded).isEqualTo(pngBytes);

        mockMvc.perform(delete("/internal/storage/files/" + storageKey))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/internal/storage/files/" + storageKey + "/content"))
            .andExpect(status().isNotFound());
    }
}
