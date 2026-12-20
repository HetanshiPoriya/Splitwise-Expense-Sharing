package com.hetanshi.splitwise.expense.split;

import com.hetanshi.splitwise.common.exception.InvalidSplitException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static com.hetanshi.splitwise.expense.split.SplitTestSupport.amounts;
import static com.hetanshi.splitwise.expense.split.SplitTestSupport.money;
import static com.hetanshi.splitwise.expense.split.SplitTestSupport.values;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SharesSplitStrategyTest {

    private final SharesSplitStrategy strategy = new SharesSplitStrategy();

    @Test
    void twoOneOneOfTwelveHundred() {
        assertThat(amounts(strategy.calculate(new BigDecimal("1200"), values("2", "1", "1"))))
                .isEqualTo(money("600.00", "300.00", "300.00"));
    }

    @Test
    void unevenRatioStillAddsUp() {
        // 100 as 1:1:1 -> same as an equal split
        assertThat(amounts(strategy.calculate(new BigDecimal("100"), values("1", "1", "1"))))
                .isEqualTo(money("33.34", "33.33", "33.33"));
    }

    @Test
    void halfSharesAreAllowed() {
        assertThat(amounts(strategy.calculate(new BigDecimal("300"), values("1.5", "1.5"))))
                .isEqualTo(money("150.00", "150.00"));
    }

    @Test
    void rejectsZeroShares() {
        assertThatThrownBy(() -> strategy.calculate(new BigDecimal("100"), values("2", "0")))
                .isInstanceOf(InvalidSplitException.class)
                .hasMessageContaining("more than 0");
    }

    @Test
    void rejectsMissingShares() {
        assertThatThrownBy(() -> strategy.calculate(new BigDecimal("100"), values("2", null)))
                .isInstanceOf(InvalidSplitException.class)
                .hasMessageContaining("Missing shares for user 2");
    }
}
