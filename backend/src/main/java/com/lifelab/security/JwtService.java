package com.lifelab.security;

import com.lifelab.config.AuthProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Component;

/** Issues and verifies the short-lived access JWT (HS256). Verification failures are never detailed. */
@Component
public class JwtService {

    static final String ISSUER = "lifelab";
    private static final String ROLES_CLAIM = "roles";

    private final SecretKey key;
    private final AuthProperties props;
    private final Clock clock;

    public JwtService(AuthProperties props, Clock clock) {
        this.props = props;
        this.clock = clock;
        this.key = Keys.hmacShaKeyFor(props.jwtSecret().getBytes(StandardCharsets.UTF_8));
    }

    public String issueAccessToken(UUID userId, Collection<String> roles) {
        Instant now = Instant.now(clock);
        return Jwts.builder()
                .issuer(ISSUER)
                .subject(userId.toString())
                .claim(ROLES_CLAIM, List.copyOf(roles))
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(props.accessTokenTtl())))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /** Empty when the token is missing, malformed, tampered with, expired or from another issuer. */
    public Optional<AuthenticatedUser> parse(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .requireIssuer(ISSUER)
                    .clock(() -> Date.from(Instant.now(clock)))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            List<?> raw = claims.get(ROLES_CLAIM, List.class);
            Set<String> roles = raw == null ? Set.of() : raw.stream().map(String::valueOf).collect(java.util.stream.Collectors.toUnmodifiableSet());
            return Optional.of(new AuthenticatedUser(UUID.fromString(claims.getSubject()), roles));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
