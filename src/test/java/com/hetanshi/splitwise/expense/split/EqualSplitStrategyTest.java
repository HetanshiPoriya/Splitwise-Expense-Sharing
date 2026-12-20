package com.hetanshi.splitwise.expense.split;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static com.hetanshi.splitwise.expense.split.SplitTestSupport.amounts;
import static com.hetanshi.splitwise.expense.split.SplitTestSupport.money;
import static com.hetanshi.splitwise.expense.split.SplitTestSupport.users;
import static org.assertj.core.api.Assertions.assertThat;

class EqualSplitStrategyTest {

    private final EqualSplitStrategy strategy = new EqualSplitStrategy();

    @Test
    void hundredBetweenThree() {
        assertThat(amounts(strategy.calculate(new BigDecimal("100.00"), users(1, 2, 3))))
                .isEqualTo(money("33.34", "33.33", "33.33"));
    }

    @Test
    void twelveHundredBetweenThree() {
        assertThat(amounts(strategy.calculate(new BigDecimal("1200"), users(1, 2, 3))))
                .isEqualTo(money("400.00", "400.00", "400.00"));
    }

    @Test
    void onePaisaBetweenThree() {
        assertThat(amounts(strategy.calculate(new BigDecimal("0.01"), users(1, 2, 3))))
                .isEqualTo(money("0.01", "0.00", "0.00"));
    }

    @Test
    void keepsTheUserOrder() {
        assertThat(strategy.calculate(new BigDecimal("10"), users(7, 3, 5)))
                .extracting(SplitResult::userId).containsExactly(7L, 3L, 5L);
    }
}
