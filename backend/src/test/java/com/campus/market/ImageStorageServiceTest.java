package com.campus.market;

import com.campus.market.config.FileStorageProperties;
import com.campus.market.exception.BusinessException;
import com.campus.market.service.ImageStorageService;
import com.campus.market.service.StoredImage;
import io.minio.BucketExistsArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImageStorageServiceTest {

    @Mock
    private MinioClient minioClient;
    @Mock
    private ObjectProvider<MinioClient> provider;

    private ImageStorageService service;

    @BeforeEach
    void setUp() {
        FileStorageProperties properties = new FileStorageProperties(
                "minio", "./uploads", "http://localhost:9000", "test-access", "test-secret",
                "campus-market", "http://localhost:9000");
        service = new ImageStorageService(properties, provider);
        when(provider.getIfAvailable()).thenReturn(minioClient);
    }

    @Test
    void shouldUploadJpegWithUuidObjectNameAndInitializeBucketOnlyOnce() throws Exception {
        when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenReturn(false);
        MockMultipartFile jpeg = jpeg("photo-original-name.jpg");

        StoredImage first = service.store(jpeg);
        StoredImage second = service.store(jpeg("another-name.jpg"));

        assertThat(first.objectName()).matches("goods/\\d{4}/\\d{2}/[0-9a-f]{32}\\.jpg");
        assertThat(first.objectName()).doesNotContain("photo-original-name");
        assertThat(first.url()).isEqualTo("http://localhost:9000/campus-market/" + first.objectName());
        assertThat(second.objectName()).isNotEqualTo(first.objectName());
        verify(minioClient, times(1)).bucketExists(any(BucketExistsArgs.class));
        verify(minioClient, times(1)).makeBucket(any());
        verify(minioClient, times(1)).setBucketPolicy(any());
        ArgumentCaptor<PutObjectArgs> putArgs = ArgumentCaptor.forClass(PutObjectArgs.class);
        verify(minioClient, times(2)).putObject(putArgs.capture());
        assertThat(putArgs.getAllValues()).allSatisfy(args ->
                assertThat(args.object()).startsWith("goods/"));
    }

    @Test
    void shouldExposeUnderstandableErrorWhenMinioIsUnavailable() throws Exception {
        when(minioClient.bucketExists(any(BucketExistsArgs.class)))
                .thenThrow(new IllegalStateException("connection refused"));

        assertThatThrownBy(() -> service.store(jpeg("goods.jpg")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("MinIO图片存储服务暂不可用");
    }

    private MockMultipartFile jpeg(String filename) {
        return new MockMultipartFile("file", filename, MediaType.IMAGE_JPEG_VALUE,
                new byte[]{(byte) 0xff, (byte) 0xd8, (byte) 0xff, (byte) 0xe0, 0, 0, 0, 0, 0, 0, 0, 0});
    }
}
