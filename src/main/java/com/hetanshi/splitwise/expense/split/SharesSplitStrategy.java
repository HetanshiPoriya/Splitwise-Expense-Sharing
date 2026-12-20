package com.hetanshi.splitwise.expense.split;

import com.hetanshi.splitwise.expense.SplitType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * Each person's number of shares is given; the total is divided in that ratio.
 * 1200 as 2:1:1 -> 600 / 300 / 300.
 * Useful when, say, a couple counts as 2 shares and singles as 1.
 */
@Component
public class SharesSplitStrategy implements SplitStrategy {

    @Override
    public SplitType type() {
        return SplitType.SHARES;
    }

    @Override
    public List<SplitResult> calculate(BigDecimal total, List<SplitInput> inputs) {
        List<BigDecimal> shares = SplitValues.require(inputs, "shares", false);
        SplitValues.requireMaxDecimals(inputs, 2, "shares");
        return SplitResults.zip(inputs, MoneyAllocator.allocate(total, shares));
    }
}
