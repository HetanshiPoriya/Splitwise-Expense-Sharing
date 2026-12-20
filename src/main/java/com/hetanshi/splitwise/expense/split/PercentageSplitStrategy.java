package com.hetanshi.splitwise.expense.split;

import com.hetanshi.splitwise.common.exception.InvalidSplitException;
import com.hetanshi.splitwise.expense.SplitType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * Each person's percentage is given, and the percentages must add up to 100.
 * 1200 as 50% / 30% / 20% -> 600 / 360 / 240.
 * Rounding leftovers are handled by MoneyAllocator, so the amounts still add up exactly.
 */
@Component
public class PercentageSplitStrategy implements SplitStrategy {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    @Override
    public SplitType type() {
        return SplitType.PERCENTAGE;
    }

    @Override
    public List<SplitResult> calculate(BigDecimal total, List<SplitInput> inputs) {
        List<BigDecimal> percents = SplitValues.require(inputs, "percentage", true);
        SplitValues.requireMaxDecimals(inputs, 2, "percentage");

        BigDecimal sum = SplitValues.sum(percents);
        if (sum.compareTo(HUNDRED) != 0) {
            throw new InvalidSplitException("Percentages must add up to 100 (got "
                    + sum.stripTrailingZeros().toPlainString() + ")");
        }
        return SplitResults.zip(inputs, MoneyAllocator.allocate(total, percents));
    }
}
