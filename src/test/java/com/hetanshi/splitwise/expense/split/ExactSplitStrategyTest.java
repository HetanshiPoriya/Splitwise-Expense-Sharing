package com.hetanshi.splitwise.expense.split;

import com.hetanshi.splitwise.common.exception.InvalidSplitException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static com.hetanshi.splitwise.expense.split.SplitTestSupport.amounts;
import static com.hetanshi.splitwise.expense.split.SplitTestSupport.money;
import static com.hetanshi.splitwise.expense.split.SplitTestSupport.values;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExactSplitStrategyTest {

    private final ExactSplitStrategy strategy = new ExactSplitStrategy();

    @Test
    void usesTheGivenAmounts() {
        assertThat(amounts(strategy.calculate(new BigDecimal("1200"), values("500", "400", "300"))))
                .isEqualTo(money("500.00", "400.00", "300.00"));
    }

    @Test
    void allowsZeroForSomeone() {
        assertThat(amounts(strategy.calculate(new BigDecimal("100"), values("100", "0"))))
                .isEqualTo(money("100.00", "0.00"));
    }

    @Test
    void rejectsAmountsThatDontAddUpToTheTotal() {
        assertThatThrownBy(() -> strategy.calculate(new BigDecimal("1200"), values("500", "400", "200")))
                .isInstanceOf(InvalidSplitException.class)
                .hasMessage("Exact amounts must add up to 1200 (got 1100)");
    }

    @Test
    void rejectsAMissingAmount() {
        assertThatThrownBy(() -> strategy.calculate(new BigDecimal("100"), values("100", null)))
                .isInstanceOf(InvalidSplitException.class)
                .hasMessageContaining("Missing amount for user 2");
    }

    @Test
    void rejectsNegativeAmounts() {
        assertThatThrownBy(() -> strategy.calculate(new BigDecimal("100"), values("150", "-50")))
                .isInstanceOf(InvalidSplitException.class)
                .hasMessageContaining("0 or more");
    }

    @Test
    void rejectsFractionsOfAPaisa() {
        assertThatThrownBy(() -> strategy.calculate(new BigDecimal("100"), values("50.005", "49.995")))
                .isInstanceOf(InvalidSplitException.class)
                .hasMessageContaining("2 decimal places");
    }
}
