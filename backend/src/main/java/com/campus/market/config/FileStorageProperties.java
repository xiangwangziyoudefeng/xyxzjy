package com.campus.market.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;

/**
 * External storage settings for user-uploaded files.
 */
@ConfigurationProperties(prefix = "app.storage")
public record FileStorageProperties(
        String provider,
        String uploadDir,
        String minioEndpoint,
        String minioAccessKey,
        String minioSecretKey,
        String minioBucket,
        String publicUrlPrefix
) {

    public FileStorageProperties {
        provider = provider == null || provider.isBlank() ? "local" : provider.trim().toLowerCase();
        uploadDir = uploadDir == null || uploadDir.isBlank() ? "./uploads" : uploadDir.trim();
        minioEndpoint = minioEndpoint == null ? "" : minioEndpoint.trim();
        minioAccessKey = minioAccessKey == null ? "" : minioAccessKey.trim();
        minioSecretKey = minioSecretKey == null ? "" : minioSecretKey.trim();
        minioBucket = minioBucket == null || minioBucket.isBlank() ? "campus-market" : minioBucket.trim();
        publicUrlPrefix = publicUrlPrefix == null || publicUrlPrefix.isBlank()
                ? "/storage" : publicUrlPrefix.trim().replaceAll("/+$", "");
    }

    public Path uploadRoot() {
        return Path.of(uploadDir).toAbsolutePath().normalize();
    }

    public boolean minioEnabled() {
        return "minio".equals(provider);
    }
}
