package com.hetanshi.splitwise.expense.split;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Small helper shared by the strategies. */
final class SplitResults {

    private SplitResults() {
    }

    /** Pairs each input's user with the amount at the same position. */
    static List<SplitResult> zip(List<SplitInput> inputs, List<BigDecimal> amounts) {
        List<SplitResult> results = new ArrayList<>(inputs.size());
        for (int i = 0; i < inputs.size(); i++) {
            results.add(new SplitResult(inputs.get(i).userId(), amounts.get(i)));
        }
        return results;
    }
}
