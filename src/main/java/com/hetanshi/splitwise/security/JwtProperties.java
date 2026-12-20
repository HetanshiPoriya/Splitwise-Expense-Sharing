package com.hetanshi.splitwise.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Binds app.jwt.* from application.yml. */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, long expirationMinutes) {
}
