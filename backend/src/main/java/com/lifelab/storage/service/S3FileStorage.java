package com.lifelab.storage.service;

import com.lifelab.config.StorageProperties;
import jakarta.annotation.PreDestroy;
import java.io.InputStream;
import java.net.URI;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

/** Production storage on any S3-compatible service (AWS S3, Cloudflare R2, MinIO). Buckets stay private. */
@Component
@ConditionalOnProperty(name = "lifelab.storage.type", havingValue = "s3")
public class S3FileStorage implements FileStorage {

    private final S3Client client;
    private final String bucket;

    public S3FileStorage(StorageProperties props) {
        StorageProperties.S3 s3 = props.s3();
        require(s3.bucket(), "lifelab.storage.s3.bucket");
        require(s3.accessKey(), "lifelab.storage.s3.access-key");
        require(s3.secretKey(), "lifelab.storage.s3.secret-key");
        this.bucket = s3.bucket();

        var builder = S3Client.builder()
                .httpClient(UrlConnectionHttpClient.create())
                .region(Region.of(s3.region()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(s3.accessKey(), s3.secretKey())))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(s3.pathStyle()).build())
                // R2 and older MinIO reject the SDK's newer default additional-checksum headers.
                .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
                .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED);
        if (s3.endpoint() != null && !s3.endpoint().isBlank()) {
            builder.endpointOverride(URI.create(s3.endpoint()));
        }
        this.client = builder.build();
    }

    @Override
    public void put(String key, byte[] content, String contentType) {
        try {
            client.putObject(
                    PutObjectRequest.builder().bucket(bucket).key(StorageKeys.requireValid(key)).contentType(contentType).build(),
                    RequestBody.fromBytes(content));
        } catch (S3Exception e) {
            throw new StorageException("Could not store file", e);
        }
    }

    @Override
    public InputStream open(String key) {
        try {
            return client.getObject(GetObjectRequest.builder().bucket(bucket).key(StorageKeys.requireValid(key)).build());
        } catch (NoSuchKeyException e) {
            throw new ObjectNotFoundException(key);
        } catch (S3Exception e) {
            throw new StorageException("Could not read file", e);
        }
    }

    @Override
    public void delete(String key) {
        try {
            client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(StorageKeys.requireValid(key)).build());
        } catch (S3Exception e) {
            throw new StorageException("Could not delete file", e);
        }
    }

    @PreDestroy
    void close() {
        client.close();
    }

    private static void require(String value, String property) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(property + " must be set when lifelab.storage.type=s3");
        }
    }
}
