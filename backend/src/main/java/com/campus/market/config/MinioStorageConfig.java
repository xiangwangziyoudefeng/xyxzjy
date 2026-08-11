package com.campus.market.config;

import io.minio.MinioClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MinioStorageConfig {

    @Bean
    @ConditionalOnProperty(name = "app.storage.provider", havingValue = "minio")
    public MinioClient minioClient(FileStorageProperties properties) {
        if (properties.minioEndpoint().isBlank()
                || properties.minioAccessKey().isBlank()
                || properties.minioSecretKey().isBlank()) {
            throw new IllegalStateException("MinIO endpoint, access key and secret key must be provided by configuration");
        }
        if (properties.minioEndpoint().matches("https?://[^/]+:9001/?")) {
            throw new IllegalStateException("MinIO endpoint must use the object API port, not console port 9001");
        }
        return MinioClient.builder()
                .endpoint(properties.minioEndpoint())
                .credentials(properties.minioAccessKey(), properties.minioSecretKey())
                .build();
    }
}
