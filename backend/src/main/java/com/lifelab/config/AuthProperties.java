package com.lifelab.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/** Authentication settings ({@code lifelab.auth.*}). The JWT secret has no default outside dev/test. */
@Validated
@ConfigurationProperties(prefix = "lifelab.auth")
public record AuthProperties(
        @NotBlank @Size(min = 32, message = "JWT_SECRET must be at least 32 characters") String jwtSecret,
        @NotNull @DefaultValue("15m") Duration accessTokenTtl,
        @NotNull @DefaultValue("30d") Duration refreshTokenTtl,
        @NotNull @DefaultValue("24h") Duration verificationTokenTtl,
        @NotNull @DefaultValue("1h") Duration passwordResetTokenTtl,
        @DefaultValue("true") boolean cookieSecure,
        @NotBlank String frontendUrl) {
}
