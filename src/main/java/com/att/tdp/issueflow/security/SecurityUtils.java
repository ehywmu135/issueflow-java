package com.att.tdp.issueflow.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Convenience accessor for the authenticated user's ID stored in the SecurityContext.
 *
 * JwtFilter sets the principal to the Long userId decoded from the token.
 * Returns null for unauthenticated requests or SYSTEM-initiated actions.
 */
public class SecurityUtils {

    private SecurityUtils() {}

    /** Returns the ID of the currently authenticated user, or null if unauthenticated. */
    public static Long getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return null;
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof Long) {
            return (Long) principal;
        }
        return null;
    }
}
