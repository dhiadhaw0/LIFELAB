package com.lifelab.auth.service;

import com.lifelab.auth.repository.PasswordResetTokenRepository;
import com.lifelab.auth.repository.RefreshTokenRepository;
import com.lifelab.auth.repository.VerificationTokenRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Keeps the token tables small. Expired tokens are already unusable; this only reclaims space. */
@Slf4j
@Component
public class TokenCleanupJob {

    private final RefreshTokenRepository refresh;
    private final VerificationTokenRepository verification;
    private final PasswordResetTokenRepository reset;
    private final Clock clock;

    public TokenCleanupJob(
            RefreshTokenRepository refresh,
            VerificationTokenRepository verification,
            PasswordResetTokenRepository reset,
            Clock clock) {
        this.refresh = refresh;
        this.verification = verification;
        this.reset = reset;
        this.clock = clock;
    }

    @Scheduled(cron = "0 30 3 * * *")
    @Transactional
    public void purgeExpired() {
        // Keep a week of history so reuse of a recently expired family can still be recognised.
        Instant cutoff = Instant.now(clock).minus(Duration.ofDays(7));
        int r = refresh.deleteExpiredBefore(cutoff);
        int v = verification.deleteExpiredBefore(cutoff);
        int p = reset.deleteExpiredBefore(cutoff);
        log.info("Token cleanup removed {} refresh, {} verification, {} reset tokens", r, v, p);
    }
}
