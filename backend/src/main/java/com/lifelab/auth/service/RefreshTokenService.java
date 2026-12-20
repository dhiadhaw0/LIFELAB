package com.lifelab.auth.service;

import com.lifelab.auth.entity.RefreshToken;
import com.lifelab.auth.repository.RefreshTokenRepository;
import com.lifelab.common.exception.ApiException;
import com.lifelab.common.exception.UnauthenticatedException;
import com.lifelab.config.AuthProperties;
import com.lifelab.security.TokenGenerator;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Refresh-token lifecycle: issue, rotate with reuse detection, revoke.
 * A token is single-use. Presenting one that was already rotated means it leaked (or was replayed),
 * so every token in its family is revoked and the legitimate user is forced to log in again.
 */
@Slf4j
@Service
public class RefreshTokenService {

    public record Issued(String rawToken, UUID userId) {
    }

    private final RefreshTokenRepository repository;
    private final AuthProperties props;
    private final Clock clock;

    public RefreshTokenService(RefreshTokenRepository repository, AuthProperties props, Clock clock) {
        this.repository = repository;
        this.props = props;
        this.clock = clock;
    }

    /** Starts a new family (one per login). */
    @Transactional
    public String issueNewFamily(UUID userId, String userAgent) {
        return persist(userId, UUID.randomUUID(), userAgent).raw();
    }

    /**
     * Consumes {@code rawToken} and returns its replacement. {@code noRollbackFor} is essential: the
     * family revocation on reuse must be committed even though we then throw.
     */
    @Transactional(noRollbackFor = ApiException.class)
    public Issued rotate(String rawToken, String userAgent) {
        Instant now = Instant.now(clock);
        RefreshToken current = repository.findByTokenHash(TokenGenerator.hash(rawToken))
                .orElseThrow(() -> new UnauthenticatedException("Invalid session"));

        if (current.isRevoked()) {
            repository.revokeFamily(current.getFamilyId(), now);
            log.warn("Refresh token reuse detected; revoked token family {}", current.getFamilyId());
            throw new UnauthenticatedException("Invalid session");
        }
        if (current.isExpired(now)) {
            throw new UnauthenticatedException("Session expired");
        }

        Persisted next = persist(current.getUserId(), current.getFamilyId(), userAgent);
        current.setRevokedAt(now);
        current.setReplacedBy(next.id());
        return new Issued(next.raw(), current.getUserId());
    }

    @Transactional
    public void revokeFamilyOf(String rawToken) {
        repository.findByTokenHash(TokenGenerator.hash(rawToken))
                .ifPresent(t -> repository.revokeFamily(t.getFamilyId(), Instant.now(clock)));
    }

    @Transactional
    public void revokeAllForUser(UUID userId) {
        repository.revokeAllForUser(userId, Instant.now(clock));
    }

    private record Persisted(String raw, UUID id) {
    }

    private Persisted persist(UUID userId, UUID familyId, String userAgent) {
        Instant now = Instant.now(clock);
        String raw = TokenGenerator.generate();
        RefreshToken token = new RefreshToken(
                userId, familyId, TokenGenerator.hash(raw), userAgent, now.plus(props.refreshTokenTtl()), now);
        repository.save(token);
        return new Persisted(raw, token.getId());
    }
}
