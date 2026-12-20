package com.lifelab.auth.service;

import com.lifelab.auth.entity.PasswordResetToken;
import com.lifelab.auth.repository.PasswordResetTokenRepository;
import com.lifelab.common.exception.InvalidTokenException;
import com.lifelab.common.util.Emails;
import com.lifelab.config.AuthProperties;
import com.lifelab.security.TokenGenerator;
import com.lifelab.user.dto.UserAccount;
import com.lifelab.user.service.UserService;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class PasswordResetService {

    private final UserService userService;
    private final PasswordResetTokenRepository tokens;
    private final RefreshTokenService refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final AuthMailer mailer;
    private final AuthProperties props;
    private final Clock clock;
    private final TransactionTemplate tx;

    public PasswordResetService(
            UserService userService,
            PasswordResetTokenRepository tokens,
            RefreshTokenService refreshTokens,
            PasswordEncoder passwordEncoder,
            AuthMailer mailer,
            AuthProperties props,
            Clock clock,
            TransactionTemplate tx) {
        this.userService = userService;
        this.tokens = tokens;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.mailer = mailer;
        this.props = props;
        this.clock = clock;
        this.tx = tx;
    }

    /** Always silent: the response never reveals whether the address is registered. */
    public void requestReset(String email) {
        userService.findByEmail(Emails.normalize(email))
                .filter(UserAccount::enabled)
                .ifPresent(a -> mailer.sendPasswordReset(a.email(), a.displayName(), issueToken(a.id())));
    }

    /**
     * Sets the new password, consumes the token and signs the account out everywhere. Completing a reset
     * proves control of the mailbox, so the address is also marked verified.
     */
    @Transactional
    public void reset(String rawToken, String newPassword) {
        Instant now = Instant.now(clock);
        PasswordResetToken token = tokens.findByTokenHash(TokenGenerator.hash(rawToken))
                .filter(t -> t.isUsable(now))
                .orElseThrow(InvalidTokenException::new);
        token.setUsedAt(now);
        userService.updatePassword(token.getUserId(), passwordEncoder.encode(newPassword));
        userService.markEmailVerified(token.getUserId());
        refreshTokens.revokeAllForUser(token.getUserId());
    }

    private String issueToken(UUID userId) {
        return tx.execute(status -> {
            Instant now = Instant.now(clock);
            tokens.invalidateAllForUser(userId, now);
            String raw = TokenGenerator.generate();
            tokens.save(new PasswordResetToken(userId, TokenGenerator.hash(raw), now.plus(props.passwordResetTokenTtl()), now));
            return raw;
        });
    }
}
