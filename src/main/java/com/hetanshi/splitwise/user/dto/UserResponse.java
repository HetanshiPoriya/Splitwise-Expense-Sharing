package com.hetanshi.splitwise.user.dto;

import com.hetanshi.splitwise.user.User;

/** What the API shows about a user. Never the entity itself. */
public record UserResponse(Long id, String name, String email) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail());
    }
}
