package com.lifelab.auth.service;

import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.BusinessRuleException;
import com.lifelab.common.exception.ErrorCode;
import com.lifelab.common.exception.ForbiddenOperationException;
import com.lifelab.common.exception.UnauthenticatedException;
import com.lifelab.common.util.Emails;
import com.lifelab.security.JwtService;
import com.lifelab.user.dto.UserAccount;
import com.lifelab.user.service.UserService;
import jakarta.annotation.PostConstruct;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/** Login, silent refresh and logout. */
@Service
public class SessionService {

    public record Session(String accessToken, String refreshToken, UserAccount account) {
    }

    private final UserService userService;
    private final RefreshTokenService refreshTokens;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    /** Compared against when the e-mail is unknown, so unknown and wrong-password cost the same time. */
    private String dummyHash;

    public SessionService(
            UserService userService,
            RefreshTokenService refreshTokens,
            JwtService jwtService,
            PasswordEncoder passwordEncoder) {
        this.userService = userService;
        this.refreshTokens = refreshTokens;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
    }

    @PostConstruct
    void init() {
        this.dummyHash = passwordEncoder.encode("lifelab-timing-equaliser");
    }

    public Session login(String email, String password, String userAgent) {
        Optional<UserAccount> found = userService.findByEmail(Emails.normalize(email));
        boolean passwordOk = passwordEncoder.matches(password, found.map(UserAccount::passwordHash).orElse(dummyHash));
        if (found.isEmpty() || !passwordOk) {
            throw new UnauthenticatedException(ErrorCode.INVALID_CREDENTIALS, "Invalid email or password");
        }
        UserAccount account = found.get();
        // Only reachable with the correct password, so these messages do not help an attacker enumerate.
        if (!account.enabled()) {
            throw new ForbiddenOperationException(ErrorCode.ACCOUNT_DISABLED, "This account has been disabled");
        }
        if (!account.emailVerified()) {
            throw new ForbiddenOperationException(ErrorCode.EMAIL_NOT_VERIFIED, "Please verify your e-mail address first");
        }
        userService.recordLogin(account.id());
        String refresh = refreshTokens.issueNewFamily(account.id(), userAgent);
        return new Session(jwtService.issueAccessToken(account.id(), account.roles()), refresh, account);
    }

    public Session refresh(String rawRefreshToken, String userAgent) {
        RefreshTokenService.Issued issued = refreshTokens.rotate(rawRefreshToken, userAgent);
        // Roles and account status are re-read on every refresh, so changes apply within one access-token TTL.
        UserAccount account = userService.findById(issued.userId())
                .filter(a -> a.enabled() && a.emailVerified())
                .orElse(null);
        if (account == null) {
            refreshTokens.revokeAllForUser(issued.userId());
            throw new UnauthenticatedException("Invalid session");
        }
        return new Session(jwtService.issueAccessToken(account.id(), account.roles()), issued.rawToken(), account);
    }

    /**
     * Changes the password of a signed-in user. Every session on every device is ended, then a fresh one is
     * issued for the device that made the change, so the user is not logged out of the page they are on.
     */
    public Session changePassword(UUID userId, String currentPassword, String newPassword, String userAgent) {
        UserAccount account = userService.findById(userId)
                .filter(UserAccount::enabled)
                .orElseThrow(() -> new UnauthenticatedException("Session is no longer valid"));
        if (!passwordEncoder.matches(currentPassword, account.passwordHash())) {
            throw new BadRequestException(ErrorCode.INVALID_CURRENT_PASSWORD, "The current password is incorrect");
        }
        if (passwordEncoder.matches(newPassword, account.passwordHash())) {
            throw new BusinessRuleException("Choose a password you have not used before");
        }
        userService.updatePassword(userId, passwordEncoder.encode(newPassword));
        refreshTokens.revokeAllForUser(userId);
        String refresh = refreshTokens.issueNewFamily(userId, userAgent);
        return new Session(jwtService.issueAccessToken(userId, account.roles()), refresh, account);
    }

    public void logout(String rawRefreshToken) {
        if (rawRefreshToken != null) {
            refreshTokens.revokeFamilyOf(rawRefreshToken);
        }
    }
}
