package com.lifelab.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lifelab.config.StorageProperties;
import com.lifelab.storage.model.FilePurpose;
import com.lifelab.storage.service.ObjectNotFoundException;
import com.lifelab.storage.service.S3FileStorage;
import com.lifelab.storage.service.StorageKeys;
import java.net.URI;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.MinIOContainer;
import org.testcontainers.utility.DockerImageName;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;

/** Verifies the S3 implementation against a real S3-compatible server (MinIO), not a mock. */
class S3FileStorageTest {

    // The official minio/minio image is no longer published on Docker Hub; this is a public MinIO build.
    static MinIOContainer minio = new MinIOContainer(
            DockerImageName.parse("chainguard/minio:latest").asCompatibleSubstituteFor("minio/minio"));
    static S3FileStorage storage;

    @BeforeAll
    static void start() {
        minio.start();
        try (S3Client admin = S3Client.builder()
                .httpClient(UrlConnectionHttpClient.create())
                .region(Region.US_EAST_1)
                .endpointOverride(URI.create(minio.getS3URL()))
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(minio.getUserName(), minio.getPassword())))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
                .build()) {
            admin.createBucket(CreateBucketRequest.builder().bucket("lifelab-test").build());
        }
        storage = new S3FileStorage(new StorageProperties(
                StorageProperties.Type.S3, new StorageProperties.Local("x"),
                new StorageProperties.S3("lifelab-test", "us-east-1", minio.getS3URL(), minio.getUserName(), minio.getPassword(), true),
                new StorageProperties.Limits(1, 1, 1, 64, 64)));
    }

    @AfterAll
    static void stop() {
        minio.stop();
    }

    @Test
    void storesReadsAndDeletesObjects() throws Exception {
        String key = StorageKeys.generate(FilePurpose.POST_COVER, UUID.randomUUID(), "png");
        storage.put(key, "payload".getBytes(), "image/png");

        try (var in = storage.open(key)) {
            assertThat(new String(in.readAllBytes())).isEqualTo("payload");
        }
        storage.delete(key);
        assertThatThrownBy(() -> storage.open(key)).isInstanceOf(ObjectNotFoundException.class);
        storage.delete(key); // idempotent
    }

    @Test
    void refusesKeysThatWereNotGeneratedByTheServer() {
        assertThatThrownBy(() -> storage.put("../../evil", new byte[1], "image/png")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void failsFastWithoutCredentials() {
        assertThatThrownBy(() -> new S3FileStorage(new StorageProperties(
                StorageProperties.Type.S3, new StorageProperties.Local("x"),
                new StorageProperties.S3("b", "auto", null, null, null, true),
                new StorageProperties.Limits(1, 1, 1, 64, 64))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("access-key");
    }
}
