package com.att.tdp.issueflow.security;

import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory store of invalidated JWT tokens.
 *
 * When a user logs out, their token is added here. JwtUtil checks this set before
 * accepting a token as valid, so logged-out tokens are rejected even if they have not
 * yet reached their expiry time. The set is backed by a ConcurrentHashMap to be safe
 * under concurrent requests. Tokens are never removed — in production this could be
 * bounded to token lifetimes, but for the scope of this project simplicity is preferred.
 */
@Component
public class TokenDenyList {

    private final Set<String> invalidatedTokens = Collections.newSetFromMap(new ConcurrentHashMap<>());

    public void invalidate(String token) {
        invalidatedTokens.add(token);
    }

    public boolean isInvalidated(String token) {
        return invalidatedTokens.contains(token);
    }
}
