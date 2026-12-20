package com.hetanshi.splitwise.expense.split;

import com.hetanshi.splitwise.common.exception.InvalidSplitException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/**
 * Splits an amount equally, to the paisa, so the shares always add up to the total.
 *
 * Example: 100.00 between 3 people.
 *   base      = 100.00 / 3 rounded DOWN = 33.33
 *   remainder = 100.00 - 33.33 * 3      = 0.01  -> 1 paisa left over
 *   the first person gets the extra paisa: 33.34, 33.33, 33.33  (sum = 100.00)
 */
@Component
public class EqualSplitter {

    private static final BigDecimal ONE_PAISA = new BigDecimal("0.01");

    public List<SplitResult> split(BigDecimal total, List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            throw new InvalidSplitException("An expense must be split between at least one person");
        }
        if (new HashSet<>(userIds).size() != userIds.size()) {
            throw new InvalidSplitException("The same person appears more than once in the split");
        }

        BigDecimal amount = total.setScale(2, RoundingMode.UNNECESSARY);
        BigDecimal people = BigDecimal.valueOf(userIds.size());

        BigDecimal base = amount.divide(people, 2, RoundingMode.DOWN);
        BigDecimal remainder = amount.subtract(base.multiply(people));
        int extraPaise = remainder.movePointRight(2).intValueExact();   // always < number of people

        List<SplitResult> results = new ArrayList<>(userIds.size());
        for (int i = 0; i < userIds.size(); i++) {
            BigDecimal share = i < extraPaise ? base.add(ONE_PAISA) : base;
            results.add(new SplitResult(userIds.get(i), share));
        }
        return results;
    }
}
