package com.hetanshi.splitwise.group.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * createdBy is temporary: once login exists, the creator comes from the token.
 */
public record CreateGroupRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull Long createdBy
) {
}
