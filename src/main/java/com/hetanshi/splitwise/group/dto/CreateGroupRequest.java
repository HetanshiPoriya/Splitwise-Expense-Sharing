package com.hetanshi.splitwise.group.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The creator is the logged-in user, taken from the token. */
public record CreateGroupRequest(@NotBlank @Size(max = 100) String name) {
}
