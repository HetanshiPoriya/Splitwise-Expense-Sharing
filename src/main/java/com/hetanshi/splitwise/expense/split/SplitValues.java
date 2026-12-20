package com.hetanshi.splitwise.expense.split;

import com.hetanshi.splitwise.common.exception.InvalidSplitException;

import java.math.BigDecimal;
import java.util.List;

/** Checks on the per-person values that EXACT, PERCENTAGE and SHARES share. */
final class SplitValues {

    private SplitValues() {
    }

    /** Every person must have a value, and it must be positive (or zero, if allowed). */
    static List<BigDecimal> require(List<SplitInput> inputs, String label, boolean allowZero) {
        return inputs.stream().map(input -> {
            BigDecimal value = input.value();
            if (value == null) {
                throw new InvalidSplitException("Missing " + label + " for user " + input.userId());
            }
            if (value.signum() < 0 || (!allowZero && value.signum() == 0)) {
                throw new InvalidSplitException(capitalize(label) + " for user " + input.userId()
                        + " must be " + (allowZero ? "0 or more" : "more than 0") + " (got " + value.toPlainString() + ")");
            }
            return value;
        }).toList();
    }

    static void requireMaxDecimals(List<SplitInput> inputs, int decimals, String label) {
        for (SplitInput input : inputs) {
            if (input.value().stripTrailingZeros().scale() > decimals) {
                throw new InvalidSplitException(capitalize(label) + " for user " + input.userId()
                        + " can have at most " + decimals + " decimal places");
            }
        }
    }

    static BigDecimal sum(List<BigDecimal> values) {
        return values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static String capitalize(String s) {
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
