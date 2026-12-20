package com.lifelab.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.lifelab.config.AuthProperties;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-0123456789-abcdefghijklmnop";

    private static AuthProperties props(String secret) {
        return new AuthProperties(secret, Duration.ofMinutes(15), Duration.ofDays(30),
                Duration.ofHours(24), Duration.ofHours(1), false, "http://localhost:3000");
    }

    private static Clock at(Instant instant) {
        return Clock.fixed(instant, ZoneOffset.UTC);
    }

    private final Instant now = Instant.parse("2026-01-01T12:00:00Z");

    @Test
    void roundTripsIdAndRoles() {
        JwtService jwt = new JwtService(props(SECRET), at(now));
        UUID id = UUID.randomUUID();
        String token = jwt.issueAccessToken(id, List.of("USER", "ADMIN"));

        var user = jwt.parse(token).orElseThrow();
        assertThat(user.id()).isEqualTo(id);
        assertThat(user.roles()).containsExactlyInAnyOrder("USER", "ADMIN");
    }

    @Test
    void acceptsTokenJustBeforeExpiryAndRejectsItAfter() {
        String token = new JwtService(props(SECRET), at(now)).issueAccessToken(UUID.randomUUID(), Set.of("USER"));

        assertThat(new JwtService(props(SECRET), at(now.plus(Duration.ofMinutes(14)))).parse(token)).isPresent();
        assertThat(new JwtService(props(SECRET), at(now.plus(Duration.ofMinutes(16)))).parse(token)).isEmpty();
    }

    @Test
    void rejectsTokensSignedWithAnotherSecret() {
        String forged = new JwtService(props("another-secret-0123456789-abcdefghijklmnopq"), at(now))
                .issueAccessToken(UUID.randomUUID(), Set.of("ADMIN"));
        assertThat(new JwtService(props(SECRET), at(now)).parse(forged)).isEmpty();
    }

    @Test
    void rejectsTamperedPayload() {
        JwtService jwt = new JwtService(props(SECRET), at(now));
        String token = jwt.issueAccessToken(UUID.randomUUID(), Set.of("USER"));
        String[] parts = token.split("\\.");
        char flipped = parts[1].charAt(5) == 'A' ? 'B' : 'A';
        String tampered = parts[0] + "." + parts[1].substring(0, 5) + flipped + parts[1].substring(6) + "." + parts[2];
        assertThat(jwt.parse(tampered)).isEmpty();
    }

    @Test
    void rejectsUnsignedAndWrongIssuerTokens() {
        JwtService jwt = new JwtService(props(SECRET), at(now));
        String unsigned = Jwts.builder().issuer("lifelab").subject(UUID.randomUUID().toString())
                .expiration(Date.from(now.plusSeconds(600))).compact();
        String wrongIssuer = Jwts.builder().issuer("someone-else").subject(UUID.randomUUID().toString())
                .expiration(Date.from(now.plusSeconds(600)))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8))).compact();

        assertThat(jwt.parse(unsigned)).isEmpty();
        assertThat(jwt.parse(wrongIssuer)).isEmpty();
    }

    @Test
    void rejectsGarbageAndBlank() {
        JwtService jwt = new JwtService(props(SECRET), at(now));
        assertThat(jwt.parse("not.a.jwt")).isEmpty();
        assertThat(jwt.parse("")).isEmpty();
        assertThat(jwt.parse(null)).isEmpty();
    }
}
