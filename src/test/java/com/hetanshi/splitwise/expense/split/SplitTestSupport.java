package com.hetanshi.splitwise.expense.split;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Helpers to keep the split tests short. */
final class SplitTestSupport {

    private SplitTestSupport() {
    }

    /** users(1, 2, 3) -> inputs for users 1, 2, 3 with no value (for EQUAL). */
    static List<SplitInput> users(long... ids) {
        List<SplitInput> inputs = new ArrayList<>();
        for (long id : ids) {
            inputs.add(new SplitInput(id, null));
        }
        return inputs;
    }

    /** values("500", "400", "300") -> users 1, 2, 3 with those values. */
    static List<SplitInput> values(String... values) {
        List<SplitInput> inputs = new ArrayList<>();
        for (int i = 0; i < values.length; i++) {
            inputs.add(new SplitInput((long) i + 1, values[i] == null ? null : new BigDecimal(values[i])));
        }
        return inputs;
    }

    static List<BigDecimal> amounts(List<SplitResult> results) {
        return results.stream().map(SplitResult::amount).toList();
    }

    static List<BigDecimal> money(String... values) {
        return java.util.Arrays.stream(values).map(BigDecimal::new).toList();
    }
}
