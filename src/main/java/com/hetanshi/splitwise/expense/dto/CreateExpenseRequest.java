package com.hetanshi.splitwise.expense.dto;

import com.hetanshi.splitwise.expense.SplitType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * paidBy can be anyone in the group (you can record that Riya paid).
 * Who created the expense is always the logged-in user, taken from the token.
 */
public record CreateExpenseRequest(
        @NotBlank @Size(max = 255) String description,

        @NotNull
        @DecimalMin(value = "0.01", message = "must be at least 0.01")
        @Digits(integer = 10, fraction = 2, message = "must have at most 2 decimal places")
        BigDecimal amount,

        @NotNull Long paidBy,
        @NotNull SplitType splitType,
        @NotNull LocalDate expenseDate,

        @NotEmpty @Valid List<SplitRequest> splits
) implements ExpenseDetails {
}
