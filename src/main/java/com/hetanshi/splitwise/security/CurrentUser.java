package com.hetanshi.splitwise.security;

/**
 * The logged-in user, as read from the JWT. This is what controllers receive with
 * {@code @AuthenticationPrincipal CurrentUser me}.
 */
public record CurrentUser(Long id, String email) {
}
