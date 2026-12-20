package com.lifelab.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Typed application settings bound from the {@code lifelab.*} namespace. */
@Validated
@ConfigurationProperties(prefix = "lifelab")
public record AppProperties(@Valid Cors cors) {

    public record Cors(@NotEmpty List<String> allowedOrigins) {
    }
}
