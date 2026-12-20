package com.hetanshi.splitwise.expense.split;

import com.hetanshi.splitwise.expense.SplitType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

/**
 * Everyone pays the same. Leftover paise go to the first people in the list:
 * 100.00 between 3 -> 33.34, 33.33, 33.33.
 */
@Component
public class EqualSplitStrategy implements SplitStrategy {

    @Override
    public SplitType type() {
        return SplitType.EQUAL;
    }

    @Override
    public List<SplitResult> calculate(BigDecimal total, List<SplitInput> inputs) {
        List<BigDecimal> equalWeights = Collections.nCopies(inputs.size(), BigDecimal.ONE);
        List<BigDecimal> amounts = MoneyAllocator.allocate(total, equalWeights);
        return SplitResults.zip(inputs, amounts);
    }
}
