package com.lifelab.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/** Per-client request limits for abuse-prone endpoints ({@code lifelab.rate-limit.*}). */
@Validated
@ConfigurationProperties(prefix = "lifelab.rate-limit")
public record RateLimitProperties(
        @DefaultValue("true") boolean enabled,
        @DefaultValue List<@Valid Rule> rules) {

    public record Rule(@NotBlank String path, @Min(1) int limit, @NotNull Duration window) {
    }
}
