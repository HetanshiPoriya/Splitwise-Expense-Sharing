package com.hetanshi.splitwise.expense.split;

import com.hetanshi.splitwise.common.exception.InvalidSplitException;
import com.hetanshi.splitwise.expense.SplitType;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Picks the right SplitStrategy for a split type.
 *
 * Spring finds every @Component that implements SplitStrategy and passes them all
 * to this constructor, so a new split type is picked up automatically.
 */
@Service
public class SplitCalculator {

    private final Map<SplitType, SplitStrategy> strategies = new EnumMap<>(SplitType.class);

    public SplitCalculator(List<SplitStrategy> strategyList) {
        for (SplitStrategy strategy : strategyList) {
            SplitStrategy previous = strategies.put(strategy.type(), strategy);
            if (previous != null) {
                throw new IllegalStateException("Two strategies for " + strategy.type());
            }
        }
    }

    public List<SplitResult> calculate(SplitType type, BigDecimal total, List<SplitInput> inputs) {
        if (inputs == null || inputs.isEmpty()) {
            throw new InvalidSplitException("An expense must be split between at least one person");
        }
        Set<Long> seen = new HashSet<>();
        for (SplitInput input : inputs) {
            if (!seen.add(input.userId())) {
                throw new InvalidSplitException("User " + input.userId() + " appears more than once in the split");
            }
        }

        SplitStrategy strategy = strategies.get(type);
        if (strategy == null) {
            throw new InvalidSplitException("Split type " + type + " is not supported");
        }
        List<SplitResult> results = strategy.calculate(total, inputs);

        // Safety net: whatever the strategy did, the shares must add up to the total exactly.
        BigDecimal sum = results.stream().map(SplitResult::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (sum.compareTo(total) != 0) {
            throw new IllegalStateException(type + " split produced " + sum + " for a total of " + total);
        }
        return results;
    }
}
