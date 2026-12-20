package com.hetanshi.splitwise.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

/**
 * Creates and checks JWTs.
 *
 * A JWT has three parts: header.payload.signature (each Base64URL encoded).
 * The payload here holds the user id (subject), email, issued-at and expiry.
 * The signature is an HMAC-SHA256 of header + payload with our secret key, so nobody
 * without the key can change the payload (e.g. swap in another user id) without it showing.
 * Note: the payload is only encoded, not encrypted. Never put secrets in it.
 */
@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);
    private static final int MIN_SECRET_BYTES = 32;   // HS256 needs a key of at least 256 bits

    private final SecretKey key;
    private final Duration lifetime;
    private final Clock clock;

    @Autowired   // two constructors: tell Spring to use this one
    public JwtService(JwtProperties properties) {
        this(properties, Clock.systemUTC());
    }

    /** Lets tests use a fixed clock, e.g. to check that expired tokens are rejected. */
    JwtService(JwtProperties properties, Clock clock) {
        this.key = buildKey(properties.secret());
        this.lifetime = Duration.ofMinutes(properties.expirationMinutes());
        this.clock = clock;
    }

    public String createToken(Long userId, String email) {
        Instant now = clock.instant();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("email", email)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(lifetime)))
                .signWith(key)
                .compact();
    }

    public long lifetimeSeconds() {
        return lifetime.toSeconds();
    }

    /**
     * Returns the user if the token's signature is valid and it hasn't expired;
     * empty for anything else (tampered, expired, malformed).
     */
    public Optional<CurrentUser> parse(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return Optional.of(new CurrentUser(Long.valueOf(claims.getSubject()), claims.get("email", String.class)));
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("Rejected JWT: {}", e.getMessage());
            return Optional.empty();
        }
    }

    private static SecretKey buildKey(String secret) {
        if (secret == null || secret.isBlank()) {
            log.warn("JWT_SECRET is not set: using a random key. Tokens will stop working when the app restarts.");
            byte[] random = new byte[MIN_SECRET_BYTES];
            new SecureRandom().nextBytes(random);
            return Keys.hmacShaKeyFor(random);
        }
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("JWT_SECRET must be at least " + MIN_SECRET_BYTES + " bytes long");
        }
        return Keys.hmacShaKeyFor(bytes);
    }
}
