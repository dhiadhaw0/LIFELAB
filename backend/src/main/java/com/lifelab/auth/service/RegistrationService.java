package com.lifelab.auth.service;

import com.lifelab.auth.entity.VerificationToken;
import com.lifelab.auth.repository.VerificationTokenRepository;
import com.lifelab.common.exception.InvalidTokenException;
import com.lifelab.common.util.Emails;
import com.lifelab.config.AuthProperties;
import com.lifelab.security.TokenGenerator;
import com.lifelab.user.dto.UserAccount;
import com.lifelab.user.service.UserService;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Registration and e-mail verification. Registration deliberately behaves identically whether or not
 * the address already exists (generic response, similar work, e-mail to the real owner) so it cannot
 * be used to find out who has an account.
 */
@Slf4j
@Service
public class RegistrationService {

    private final UserService userService;
    private final VerificationTokenRepository tokens;
    private final PasswordEncoder passwordEncoder;
    private final AuthMailer mailer;
    private final AuthProperties props;
    private final Clock clock;
    private final TransactionTemplate tx;

    public RegistrationService(
            UserService userService,
            VerificationTokenRepository tokens,
            PasswordEncoder passwordEncoder,
            AuthMailer mailer,
            AuthProperties props,
            Clock clock,
            TransactionTemplate tx) {
        this.userService = userService;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.mailer = mailer;
        this.props = props;
        this.clock = clock;
        this.tx = tx;
    }

    public void register(String email, String password, String displayName) {
        String normalized = Emails.normalize(email);
        // Hash first in every branch so response time does not reveal whether the account exists.
        String hash = passwordEncoder.encode(password);

        if (userService.findByEmail(normalized).isPresent()) {
            mailer.sendAlreadyRegistered(normalized);
            return;
        }
        UserAccount account;
        try {
            account = userService.createUser(normalized, hash, displayName.trim());
        } catch (DataIntegrityViolationException | com.lifelab.common.exception.ConflictException raceLost) {
            mailer.sendAlreadyRegistered(normalized);
            return;
        }
        mailer.sendVerification(account.email(), account.displayName(), issueVerificationToken(account.id()));
    }

    @Transactional
    public void verifyEmail(String rawToken) {
        Instant now = Instant.now(clock);
        VerificationToken token = tokens.findByTokenHash(TokenGenerator.hash(rawToken))
                .filter(t -> t.isUsable(now))
                .orElseThrow(InvalidTokenException::new);
        token.setUsedAt(now);
        userService.markEmailVerified(token.getUserId());
    }

    /** Always silent: never reveals whether the address is registered or already verified. */
    public void resendVerification(String email) {
        Optional<UserAccount> account = userService.findByEmail(Emails.normalize(email));
        account.filter(a -> !a.emailVerified() && a.enabled()).ifPresent(a ->
                mailer.sendVerification(a.email(), a.displayName(), issueVerificationToken(a.id())));
    }

    /** Not proxied (called internally), so it opens its own transaction explicitly. */
    private String issueVerificationToken(UUID userId) {
        return tx.execute(status -> {
            Instant now = Instant.now(clock);
            tokens.invalidateAllForUser(userId, now);
            String raw = TokenGenerator.generate();
            tokens.save(new VerificationToken(userId, TokenGenerator.hash(raw), now.plus(props.verificationTokenTtl()), now));
            return raw;
        });
    }
}
