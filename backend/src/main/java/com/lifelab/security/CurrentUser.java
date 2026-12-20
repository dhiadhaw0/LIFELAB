package com.lifelab.security;

import com.lifelab.common.exception.UnauthenticatedException;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Access to the caller's identity for service-layer ownership checks. Services must always scope
 * private data queries by this id (for example {@code findByIdAndUserId}) instead of trusting
 * identifiers supplied by the client.
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static AuthenticatedUser require() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
            return user;
        }
        throw new UnauthenticatedException("Authentication is required");
    }

    public static UUID id() {
        return require().id();
    }
}
