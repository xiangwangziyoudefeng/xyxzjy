package com.campus.market.service;

import com.campus.market.config.FileStorageProperties;
import com.campus.market.exception.BusinessException;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.RemoveObjectArgs;
import io.minio.PutObjectArgs;
import io.minio.SetBucketPolicyArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.net.URI;

/**
 * Validates and stores product images under an externally configurable directory.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ImageStorageService {

    private static final long MAX_IMAGE_SIZE = 5L * 1024 * 1024;
    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp"
    );

    private final FileStorageProperties properties;
    private final ObjectProvider<MinioClient> minioClientProvider;
    private final AtomicBoolean minioBucketReady = new AtomicBoolean();

    public StoredImage store(MultipartFile file) {
        return store(file, "goods/" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM")));
    }

    public StoredImage storeAvatar(MultipartFile file, Long userId) {
        return store(file, "avatars/" + userId);
    }

    private StoredImage store(MultipartFile file, String objectDirectory) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "请选择要上传的图片");
        }
        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "图片大小不能超过5MB");
        }

        String contentType = file.getContentType() == null
                ? ""
                : file.getContentType().toLowerCase(Locale.ROOT);
        String extension = ALLOWED_TYPES.get(contentType);
        if (extension == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "仅支持 JPG、PNG 或 WebP 图片");
        }
        if (!hasExpectedSignature(file, extension)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "图片内容与文件类型不匹配");
        }

        String filename = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        String objectName = objectDirectory + "/" + filename;
        if (properties.minioEnabled()) {
            return storeInMinio(file, contentType, objectName);
        }
        return storeLocally(file, objectName);
    }

    private StoredImage storeLocally(MultipartFile file, String objectName) {
        Path uploadRoot = properties.uploadRoot();
        Path target = uploadRoot.resolve(objectName).normalize();
        if (!target.startsWith(uploadRoot)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "图片文件名无效");
        }

        try {
            Files.createDirectories(target.getParent());
            Files.copy(file.getInputStream(), target);
            String url = "/uploads/" + objectName;
            return new StoredImage(url, url);
        } catch (IOException exception) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "图片存储服务暂不可用");
        }
    }

    private StoredImage storeInMinio(MultipartFile file, String contentType, String objectName) {
        MinioClient client = minioClientProvider.getIfAvailable();
        if (client == null) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "MinIO存储服务未配置");
        }
        try {
            ensureMinioBucket(client);
            try (InputStream input = file.getInputStream()) {
                client.putObject(PutObjectArgs.builder()
                        .bucket(properties.minioBucket())
                        .object(objectName)
                        .stream(input, file.getSize(), -1)
                        .contentType(contentType)
                        .build());
            }
            return new StoredImage(objectName, toPublicUrl(objectName));
        } catch (Exception exception) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "MinIO图片存储服务暂不可用");
        }
    }

    /**
     * Converts a stable database reference into a browser-facing URL while preserving legacy URLs.
     */
    public String toPublicUrl(String reference) {
        if (reference == null || reference.isBlank()) {
            return "/uploads/default-goods.svg";
        }
        String normalized = reference.trim();
        if (isObjectName(normalized)) {
            return properties.publicUrlPrefix() + "/" + properties.minioBucket() + "/" + normalized;
        }
        return normalized;
    }

    /**
     * Normalizes our own public MinIO URLs back to an object name before persistence.
     */
    public String normalizeReference(String reference) {
        if (reference == null || reference.isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "图片地址不能为空");
        }
        String normalized = reference.trim().replace('\\', '/');
        if (isConsoleAddress(normalized)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "图片地址不能使用MinIO管理控制台端口9001");
        }
        if (isObjectName(normalized)) {
            return normalized;
        }
        String publicPrefix = properties.publicUrlPrefix() + "/" + properties.minioBucket() + "/";
        if (normalized.startsWith(publicPrefix)) {
            String objectName = normalized.substring(publicPrefix.length());
            if (isObjectName(objectName)) {
                return objectName;
            }
        }
        return normalized;
    }

    public void deleteManagedObjects(Iterable<String> references) {
        if (!properties.minioEnabled()) return;
        MinioClient client = minioClientProvider.getIfAvailable();
        if (client == null) {
            log.warn("Skipping MinIO object cleanup because the client is unavailable");
            return;
        }
        for (String reference : references) {
            String objectName = extractObjectName(reference);
            if (objectName == null) continue;
            try {
                client.removeObject(RemoveObjectArgs.builder()
                        .bucket(properties.minioBucket())
                        .object(objectName)
                        .build());
            } catch (Exception exception) {
                log.warn("MinIO object cleanup failed after database commit: objectName={}, cause={}",
                        objectName, exception.getClass().getSimpleName());
            }
        }
    }

    private String extractObjectName(String reference) {
        if (reference == null || reference.isBlank()) return null;
        String normalized = reference.trim();
        if (isObjectName(normalized)) return normalized;
        String prefix = properties.publicUrlPrefix() + "/" + properties.minioBucket() + "/";
        if (normalized.startsWith(prefix)) {
            String objectName = normalized.substring(prefix.length());
            return isObjectName(objectName) ? objectName : null;
        }
        return null;
    }

    private boolean isObjectName(String value) {
        return value.matches("^(?:goods/\\d{4}/\\d{2}|avatars/\\d+)/[0-9a-fA-F-]{32,36}\\.(?:jpg|png|webp)$");
    }

    private boolean isConsoleAddress(String value) {
        if (!value.startsWith("http://") && !value.startsWith("https://")) return false;
        try {
            return URI.create(value).getPort() == 9001;
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "图片地址格式不正确");
        }
    }

    private void ensureMinioBucket(MinioClient client) throws Exception {
        if (minioBucketReady.get()) return;
        synchronized (minioBucketReady) {
            if (minioBucketReady.get()) return;
            String bucket = properties.minioBucket();
            if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }
            String policy = """
                    {"Version":"2012-10-17","Statement":[{"Effect":"Allow","Principal":{"AWS":["*"]},
                    "Action":["s3:GetObject"],"Resource":["arn:aws:s3:::%s/*"]}]}
                    """.formatted(bucket).replaceAll("\\s+", "");
            client.setBucketPolicy(SetBucketPolicyArgs.builder().bucket(bucket).config(policy).build());
            minioBucketReady.set(true);
        }
    }

    private boolean hasExpectedSignature(MultipartFile file, String extension) {
        try (InputStream input = file.getInputStream()) {
            byte[] header = input.readNBytes(12);
            return switch (extension) {
                case "jpg" -> header.length >= 3
                        && unsigned(header[0]) == 0xff && unsigned(header[1]) == 0xd8 && unsigned(header[2]) == 0xff;
                case "png" -> header.length >= 8
                        && unsigned(header[0]) == 0x89 && header[1] == 0x50 && header[2] == 0x4e && header[3] == 0x47
                        && header[4] == 0x0d && header[5] == 0x0a && header[6] == 0x1a && header[7] == 0x0a;
                case "webp" -> header.length >= 12
                        && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                        && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P';
                default -> false;
            };
        } catch (IOException exception) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "图片存储服务暂不可用");
        }
    }

    private int unsigned(byte value) {
        return value & 0xff;
    }
}
