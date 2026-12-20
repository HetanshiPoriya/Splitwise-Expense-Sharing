package com.hetanshi.splitwise.group.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Members are added by email, like inviting a friend. */
public record AddMemberRequest(@NotBlank @Email String email) {
}
