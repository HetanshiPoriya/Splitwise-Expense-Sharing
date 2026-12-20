package com.hetanshi.splitwise.security;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "test-secret-that-is-at-least-32-bytes-long!!";
    private static final Instant NOW = Instant.parse("2026-12-20T10:00:00Z");

    private static JwtService serviceAt(Instant time) {
        return new JwtService(new JwtProperties(SECRET, 60), Clock.fixed(time, ZoneOffset.UTC));
    }

    @Test
    void aTokenItCreatedIsValid() {
        JwtService jwt = serviceAt(NOW);
        String token = jwt.createToken(42L, "riya@example.com");

        assertThat(jwt.parse(token)).contains(new CurrentUser(42L, "riya@example.com"));
    }

    @Test
    void anExpiredTokenIsRejected() {
        String token = serviceAt(NOW).createToken(42L, "riya@example.com");

        JwtService twoHoursLater = serviceAt(NOW.plus(Duration.ofHours(2)));
        assertThat(twoHoursLater.parse(token)).isEmpty();
    }

    @Test
    void aTamperedTokenIsRejected() {
        JwtService jwt = serviceAt(NOW);
        String token = jwt.createToken(42L, "riya@example.com");

        // change one character of the payload: the signature no longer matches
        String[] parts = token.split("\\.");
        char c = parts[1].charAt(5);
        parts[1] = parts[1].substring(0, 5) + (c == 'A' ? 'B' : 'A') + parts[1].substring(6);
        String tampered = String.join(".", parts);

        assertThat(jwt.parse(tampered)).isEmpty();
    }

    @Test
    void aTokenSignedWithAnotherKeyIsRejected() {
        JwtService other = new JwtService(new JwtProperties("a-completely-different-secret-of-32-bytes+", 60),
                Clock.fixed(NOW, ZoneOffset.UTC));
        String token = other.createToken(42L, "riya@example.com");

        assertThat(serviceAt(NOW).parse(token)).isEmpty();
    }

    @Test
    void garbageIsRejected() {
        assertThat(serviceAt(NOW).parse("not.a.jwt")).isEmpty();
        assertThat(serviceAt(NOW).parse("")).isEmpty();
    }

    @Test
    void aShortSecretIsRefusedAtStartup() {
        assertThatThrownBy(() -> new JwtService(new JwtProperties("too-short", 60)))
                .isInstanceOf(IllegalStateException.class);
    }
}
