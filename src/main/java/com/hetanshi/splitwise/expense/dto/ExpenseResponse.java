package com.hetanshi.splitwise.expense.dto;

import com.hetanshi.splitwise.expense.Expense;
import com.hetanshi.splitwise.expense.SplitType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ExpenseResponse(
        Long id,
        Long groupId,
        String description,
        BigDecimal amount,
        Long paidBy,
        String paidByName,
        SplitType splitType,
        LocalDate expenseDate,
        List<SplitResponse> splits
) {
    public static ExpenseResponse from(Expense e) {
        return new ExpenseResponse(
                e.getId(),
                e.getGroup().getId(),
                e.getDescription(),
                e.getAmount(),
                e.getPaidBy().getId(),
                e.getPaidBy().getName(),
                e.getSplitType(),
                e.getExpenseDate(),
                e.getSplits().stream().map(SplitResponse::from).toList());
    }
}
