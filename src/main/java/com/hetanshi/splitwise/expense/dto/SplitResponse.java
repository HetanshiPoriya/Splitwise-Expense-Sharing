package com.hetanshi.splitwise.expense.dto;

import com.hetanshi.splitwise.expense.ExpenseSplit;

import java.math.BigDecimal;

public record SplitResponse(Long userId, String name, BigDecimal amountOwed) {

    public static SplitResponse from(ExpenseSplit split) {
        return new SplitResponse(split.getUser().getId(), split.getUser().getName(), split.getAmountOwed());
    }
}
