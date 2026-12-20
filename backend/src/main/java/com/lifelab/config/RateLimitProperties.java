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
        @DefaultValue List<@Valid Rule> rules,
        @DefaultValue @Valid DefaultWrites defaultWrites) {

    /**
     * A ceiling for every state-changing request that no specific rule matches (rules match one exact path, so
     * sub-resources such as {@code /posts/{id}/publish} or an autosave {@code PUT} would otherwise be unlimited). Generous
     * enough for an editor that saves every few seconds; it exists to stop a runaway client or a script, not a person.
     */
    public record DefaultWrites(@Min(1) @DefaultValue("900") int limit, @NotNull @DefaultValue("5m") Duration window) {
    }

    public record Rule(@NotBlank String path, @Min(1) int limit, @NotNull Duration window) {
    }
}
