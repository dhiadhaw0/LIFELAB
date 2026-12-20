package com.lifelab.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/** Optional AI assistant settings ({@code lifelab.assistant.*}). The key comes from the environment, never from the repository. */
@Validated
@ConfigurationProperties(prefix = "lifelab.assistant")
public record AssistantProperties(
        @DefaultValue("false") boolean enabled,
        /** Shown to people, so they know who receives their text. */
        @NotBlank @DefaultValue("Anthropic") String providerName,
        @NotBlank @DefaultValue("https://api.anthropic.com") String baseUrl,
        String apiKey,
        @NotBlank @DefaultValue("claude-haiku-5-5") String model,
        @Min(100) @Max(20000) @DefaultValue("4000") int maxInputChars,
        @Min(50) @Max(4000) @DefaultValue("600") int maxOutputTokens,
        @DefaultValue("30s") Duration timeout,
        @Min(1) @Max(1000) @DefaultValue("20") int dailyLimit) {

    /** Switched on and able to reach the provider. A missing key means "off", never an error for the person. */
    public boolean available() {
        return enabled && apiKey != null && !apiKey.isBlank();
    }
}
