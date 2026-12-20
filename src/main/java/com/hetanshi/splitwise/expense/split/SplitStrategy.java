package com.hetanshi.splitwise.expense.split;

import com.hetanshi.splitwise.expense.SplitType;

import java.math.BigDecimal;
import java.util.List;

/**
 * Strategy pattern: one implementation per split type.
 * Adding a new split type means adding one new class; nothing else changes
 * (the Open/Closed Principle).
 *
 * Implementations can assume the inputs are non-empty and have no duplicate users;
 * SplitCalculator checks that first. They must return amounts that add up to exactly total.
 */
public interface SplitStrategy {

    SplitType type();

    List<SplitResult> calculate(BigDecimal total, List<SplitInput> inputs);
}
