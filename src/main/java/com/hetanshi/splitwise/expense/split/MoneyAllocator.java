package com.hetanshi.splitwise.expense.split;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Divides an amount in proportion to weights, to the paisa, so the parts always
 * add up to exactly the total. Used by EQUAL (all weights 1), PERCENTAGE and SHARES.
 *
 * How it works (the "largest remainder" method), working in whole paise:
 *   1. Give each person their exact share rounded DOWN.
 *   2. Some paise are left over (fewer than the number of people).
 *   3. Hand them out one each, to the people whose share lost the most to rounding.
 *      Ties go to whoever comes first in the list.
 *
 * Example: 100.00 split equally between 3 -> 10000 paise, exact share 3333.33 each.
 *   rounded down: 3333 + 3333 + 3333 = 9999, so 1 paisa is left over
 *   all lost the same (0.33), so the first person gets it: 33.34, 33.33, 33.33
 */
public final class MoneyAllocator {

    private MoneyAllocator() {
    }

    public static List<BigDecimal> allocate(BigDecimal total, List<BigDecimal> weights) {
        if (weights.isEmpty()) {
            throw new IllegalArgumentException("weights must not be empty");
        }
        BigDecimal weightSum = weights.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (weightSum.signum() <= 0) {
            throw new IllegalArgumentException("weights must add up to more than 0");
        }

        BigDecimal totalPaise = total.setScale(2, RoundingMode.UNNECESSARY).movePointRight(2);

        int n = weights.size();
        long[] paise = new long[n];
        BigDecimal[] lostToRounding = new BigDecimal[n];
        long allocated = 0;
        for (int i = 0; i < n; i++) {
            BigDecimal exact = totalPaise.multiply(weights.get(i)).divide(weightSum, 10, RoundingMode.DOWN);
            BigDecimal floor = exact.setScale(0, RoundingMode.DOWN);
            paise[i] = floor.longValueExact();
            lostToRounding[i] = exact.subtract(floor);
            allocated += paise[i];
        }

        long leftover = totalPaise.longValueExact() - allocated;
        List<Integer> order = IntStream.range(0, n).boxed()
                .sorted(Comparator.comparing((Integer i) -> lostToRounding[i]).reversed()
                        .thenComparing(i -> i))
                .toList();
        for (int k = 0; k < leftover; k++) {
            paise[order.get(k % n)]++;
        }

        List<BigDecimal> result = new ArrayList<>(n);
        for (long p : paise) {
            result.add(BigDecimal.valueOf(p, 2));
        }
        return result;
    }
}
