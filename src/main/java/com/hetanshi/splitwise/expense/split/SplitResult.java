package com.hetanshi.splitwise.expense.split;

import java.math.BigDecimal;

/** How much one user owes for one expense. */
public record SplitResult(Long userId, BigDecimal amount) {
}
