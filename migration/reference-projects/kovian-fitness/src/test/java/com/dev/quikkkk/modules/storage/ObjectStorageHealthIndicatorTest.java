package com.dev.quikkkk.modules.storage;

import com.dev.quikkkk.modules.storage.config.ObjectStorageProperties;
import com.dev.quikkkk.modules.storage.health.ObjectStorageHealthIndicator;
import io.minio.BucketExistsArgs;
import io.minio.MinioClient;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ObjectStorageHealthIndicatorTest {

    @Test
    void shouldReportUnknownWhenStorageIsNotConfigured() {
        ObjectStorageProperties properties = new ObjectStorageProperties();
        properties.setEndpoint("");
        properties.setAccessKey("");
        properties.setSecretKey("");
        properties.setBucket("team-rk");

        ObjectStorageHealthIndicator indicator = new ObjectStorageHealthIndicator(mock(MinioClient.class), properties);

        var health = indicator.health();

        assertThat(health.getStatus().getCode()).isEqualTo("UNKNOWN");
        assertThat(health.getDetails()).containsEntry("configured", false);
    }

    @Test
    void shouldReportDownWhenConfiguredBucketDoesNotExist() throws Exception {
        ObjectStorageProperties properties = configuredProperties();
        MinioClient client = mock(MinioClient.class);
        when(client.bucketExists(any(BucketExistsArgs.class))).thenReturn(false);

        ObjectStorageHealthIndicator indicator = new ObjectStorageHealthIndicator(client, properties);

        var health = indicator.health();

        assertThat(health.getStatus().getCode()).isEqualTo("DOWN");
        assertThat(health.getDetails()).containsEntry("bucketExists", false);
    }

    @Test
    void shouldReportUpWhenConfiguredBucketExists() throws Exception {
        ObjectStorageProperties properties = configuredProperties();
        MinioClient client = mock(MinioClient.class);
        when(client.bucketExists(any(BucketExistsArgs.class))).thenReturn(true);

        ObjectStorageHealthIndicator indicator = new ObjectStorageHealthIndicator(client, properties);

        var health = indicator.health();

        assertThat(health.getStatus().getCode()).isEqualTo("UP");
        assertThat(health.getDetails()).containsEntry("bucketExists", true);
    }

    @Test
    void shouldReportDownWhenStorageProbeFails() throws Exception {
        ObjectStorageProperties properties = configuredProperties();
        MinioClient client = mock(MinioClient.class);
        when(client.bucketExists(any(BucketExistsArgs.class))).thenThrow(new RuntimeException("storage unavailable"));

        ObjectStorageHealthIndicator indicator = new ObjectStorageHealthIndicator(client, properties);

        var health = indicator.health();

        assertThat(health.getStatus().getCode()).isEqualTo("DOWN");
        assertThat(health.getDetails()).containsEntry("configured", true);
    }

    private ObjectStorageProperties configuredProperties() {
        ObjectStorageProperties properties = new ObjectStorageProperties();
        properties.setEndpoint("https://storage.example.com");
        properties.setAccessKey("access");
        properties.setSecretKey("secret");
        properties.setBucket("team-rk");
        return properties;
    }
}
