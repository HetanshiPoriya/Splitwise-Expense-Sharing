package com.hetanshi.splitwise.auth.dto;

import com.hetanshi.splitwise.user.dto.UserResponse;

/** Send the token back on every request as: Authorization: Bearer <token> */
public record AuthResponse(
        String token,
        String tokenType,
        long expiresInSeconds,
        UserResponse user
) {
}
