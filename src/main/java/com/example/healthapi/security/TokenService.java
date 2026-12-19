package com.example.healthapi.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mock OAuth2 client-credentials token issuer. Tokens are random, kept in memory,
 * and expire after {@code demo.oauth.tokenTtl} (default 1 hour). Demo only: tokens
 * are lost on restart and not shared between instances.
 */
@Service
public class TokenService {

    private final String clientId;
    private final String clientSecret;
    private final Duration ttl;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Instant> tokens = new ConcurrentHashMap<>();

    public TokenService(@Value("${demo.oauth.clientId}") String clientId,
                        @Value("${demo.oauth.clientSecret}") String clientSecret,
                        @Value("${demo.oauth.tokenTtl:PT1H}") Duration ttl) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.ttl = ttl;
    }

    public boolean clientMatches(String id, String secret) {
        // Non-short-circuit & so both comparisons always run.
        return constantTimeEquals(clientId, id) & constantTimeEquals(clientSecret, secret);
    }

    public String issue() {
        purgeExpired();
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokens.put(token, Instant.now().plus(ttl));
        return token;
    }

    public boolean isValid(String token) {
        Instant expiry = tokens.get(token);
        if (expiry == null) {
            return false;
        }
        if (Instant.now().isAfter(expiry)) {
            tokens.remove(token);
            return false;
        }
        return true;
    }

    public long ttlSeconds() {
        return ttl.toSeconds();
    }

    private void purgeExpired() {
        Instant now = Instant.now();
        tokens.values().removeIf(now::isAfter);
    }

    private static boolean constantTimeEquals(String expected, String actual) {
        if (actual == null) {
            return false;
        }
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), actual.getBytes(StandardCharsets.UTF_8));
    }
}
