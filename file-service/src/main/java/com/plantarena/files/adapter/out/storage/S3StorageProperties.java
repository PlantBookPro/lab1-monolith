package com.plantarena.files.adapter.out.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "plantarena.files.storage.s3")
public record S3StorageProperties(
    String endpoint,
    String accessKey,
    String secretKey,
    String bucket,
    String region
) {
}
