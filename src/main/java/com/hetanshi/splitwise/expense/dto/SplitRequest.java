package com.hetanshi.splitwise.expense.dto;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * One person in the split. For EQUAL only userId matters; value will hold the
 * amount / percentage / number of shares for the other split types.
 */
public record SplitRequest(
        @NotNull Long userId,
        BigDecimal value
) {
}
