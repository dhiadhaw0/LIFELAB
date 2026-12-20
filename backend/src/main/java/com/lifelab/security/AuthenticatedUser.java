package com.lifelab.security;

import java.util.Set;
import java.util.UUID;

/**
 * Principal placed in the SecurityContext for an authenticated request. Deliberately minimal:
 * only the id and roles travel in the JWT (no e-mail or profile data).
 */
public record AuthenticatedUser(UUID id, Set<String> roles) {
}
