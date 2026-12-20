package com.hetanshi.splitwise.expense.split;

import com.hetanshi.splitwise.common.exception.InvalidSplitException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static com.hetanshi.splitwise.expense.split.SplitTestSupport.amounts;
import static com.hetanshi.splitwise.expense.split.SplitTestSupport.money;
import static com.hetanshi.splitwise.expense.split.SplitTestSupport.values;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PercentageSplitStrategyTest {

    private final PercentageSplitStrategy strategy = new PercentageSplitStrategy();

    @Test
    void fiftyThirtyTwentyOfTwelveHundred() {
        assertThat(amounts(strategy.calculate(new BigDecimal("1200"), values("50", "30", "20"))))
                .isEqualTo(money("600.00", "360.00", "240.00"));
    }

    @Test
    void roundingStillAddsUpToTheTotal() {
        // 100 as 33.33% / 33.33% / 33.34% -> 33.33 / 33.33 / 33.34
        List<SplitResult> result = strategy.calculate(new BigDecimal("100"), values("33.33", "33.33", "33.34"));
        assertThat(amounts(result)).isEqualTo(money("33.33", "33.33", "33.34"));
    }

    @Test
    void awkwardAmountAddsUp() {
        // 10.00 at 1/3 each can't be exact; the parts must still add up to 10.00
        List<SplitResult> result = strategy.calculate(new BigDecimal("10.00"), values("33.33", "33.33", "33.34"));
        BigDecimal sum = amounts(result).stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(sum).isEqualByComparingTo("10.00");
    }

    @Test
    void rejectsPercentagesThatDontAddUpTo100() {
        assertThatThrownBy(() -> strategy.calculate(new BigDecimal("1200"), values("50", "30", "10")))
                .isInstanceOf(InvalidSplitException.class)
                .hasMessage("Percentages must add up to 100 (got 90)");
    }

    @Test
    void rejectsMoreThan100() {
        assertThatThrownBy(() -> strategy.calculate(new BigDecimal("1200"), values("60", "50")))
                .isInstanceOf(InvalidSplitException.class)
                .hasMessage("Percentages must add up to 100 (got 110)");
    }

    @Test
    void rejectsNegativePercentages() {
        assertThatThrownBy(() -> strategy.calculate(new BigDecimal("100"), values("120", "-20")))
                .isInstanceOf(InvalidSplitException.class);
    }
}
