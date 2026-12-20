package com.lifelab.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/** File storage settings ({@code lifelab.storage.*}). */
@Validated
@ConfigurationProperties(prefix = "lifelab.storage")
public record StorageProperties(
        @NotNull @DefaultValue("local") Type type,
        @DefaultValue Local local,
        @DefaultValue S3 s3,
        @DefaultValue Limits limits) {

    public enum Type { LOCAL, S3 }

    /** Local filesystem root (development). Relative paths resolve against the working directory. */
    public record Local(@DefaultValue("./uploads") String rootDir) {
    }

    /** S3-compatible object storage: AWS S3, Cloudflare R2, MinIO... Credentials come from the environment. */
    public record S3(
            String bucket,
            @DefaultValue("auto") String region,
            /** Blank for AWS S3; set for R2 (https://ACCOUNT.r2.cloudflarestorage.com) or MinIO. */
            String endpoint,
            String accessKey,
            String secretKey,
            @DefaultValue("true") boolean pathStyle) {
    }

    public record Limits(
            @Min(1) @DefaultValue("5242880") long maxAvatarBytes,
            @Min(1) @DefaultValue("10485760") long maxFileBytes,
            /** Decoded pixel budget; guards against decompression bombs (a 30 MP image needs ~120 MB). */
            @Min(1) @DefaultValue("30000000") long maxImagePixels,
            @Min(64) @DefaultValue("2048") int maxImageDimension,
            @Min(64) @DefaultValue("512") int avatarSize) {
    }
}
