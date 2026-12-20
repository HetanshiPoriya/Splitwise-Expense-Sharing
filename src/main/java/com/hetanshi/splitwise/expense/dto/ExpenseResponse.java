package com.hetanshi.splitwise.expense.dto;

import com.hetanshi.splitwise.expense.Expense;
import com.hetanshi.splitwise.expense.SplitType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** version: send it back when editing, so a stale edit can be detected. */
public record ExpenseResponse(
        Long id,
        Long groupId,
        String description,
        BigDecimal amount,
        Long paidBy,
        String paidByName,
        Long createdBy,
        SplitType splitType,
        LocalDate expenseDate,
        List<SplitResponse> splits,
        Long version
) {
    public static ExpenseResponse from(Expense e) {
        return new ExpenseResponse(
                e.getId(),
                e.getGroup().getId(),
                e.getDescription(),
                e.getAmount(),
                e.getPaidBy().getId(),
                e.getPaidBy().getName(),
                e.getCreatedBy().getId(),
                e.getSplitType(),
                e.getExpenseDate(),
                e.getSplits().stream().map(SplitResponse::from).toList(),
                e.getVersion());
    }
}
