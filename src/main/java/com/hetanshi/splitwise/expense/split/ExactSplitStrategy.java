package com.hetanshi.splitwise.expense.split;

import com.hetanshi.splitwise.common.exception.InvalidSplitException;
import com.hetanshi.splitwise.expense.SplitType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Each person's amount is given in rupees, and the amounts must add up to the total.
 * 1200 as 500 / 400 / 300 -> exactly that.
 */
@Component
public class ExactSplitStrategy implements SplitStrategy {

    @Override
    public SplitType type() {
        return SplitType.EXACT;
    }

    @Override
    public List<SplitResult> calculate(BigDecimal total, List<SplitInput> inputs) {
        List<BigDecimal> amounts = SplitValues.require(inputs, "amount", true);
        SplitValues.requireMaxDecimals(inputs, 2, "amount");

        BigDecimal sum = SplitValues.sum(amounts);
        if (sum.compareTo(total) != 0) {
            throw new InvalidSplitException("Exact amounts must add up to " + total.toPlainString()
                    + " (got " + sum.toPlainString() + ")");
        }
        List<BigDecimal> scaled = amounts.stream().map(a -> a.setScale(2, RoundingMode.UNNECESSARY)).toList();
        return SplitResults.zip(inputs, scaled);
    }
}
