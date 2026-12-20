package com.hetanshi.splitwise.expense.split;

import java.math.BigDecimal;

/**
 * One person in a split, as the client sent it.
 * What value means depends on the split type:
 * EQUAL -> ignored, EXACT -> rupees, PERCENTAGE -> percent, SHARES -> number of shares.
 */
public record SplitInput(Long userId, BigDecimal value) {
}
