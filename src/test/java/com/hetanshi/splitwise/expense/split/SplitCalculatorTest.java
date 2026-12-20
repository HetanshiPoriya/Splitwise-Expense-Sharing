package com.hetanshi.splitwise.expense.split;

import com.hetanshi.splitwise.common.exception.InvalidSplitException;
import com.hetanshi.splitwise.expense.SplitType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static com.hetanshi.splitwise.expense.split.SplitTestSupport.users;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SplitCalculatorTest {

    private final SplitCalculator calculator = new SplitCalculator(List.of(new EqualSplitStrategy()));

    @Test
    void delegatesToTheStrategyForTheType() {
        List<SplitResult> result = calculator.calculate(SplitType.EQUAL, new BigDecimal("90"), users(1, 2, 3));
        assertThat(result).extracting(SplitResult::amount).containsOnly(new BigDecimal("30.00"));
    }

    @Test
    void rejectsAnEmptySplit() {
        assertThatThrownBy(() -> calculator.calculate(SplitType.EQUAL, new BigDecimal("10"), List.of()))
                .isInstanceOf(InvalidSplitException.class);
    }

    @Test
    void rejectsTheSamePersonTwice() {
        assertThatThrownBy(() -> calculator.calculate(SplitType.EQUAL, new BigDecimal("10"), users(1, 2, 1)))
                .isInstanceOf(InvalidSplitException.class)
                .hasMessageContaining("more than once");
    }

    @Test
    void rejectsATypeWithNoStrategy() {
        assertThatThrownBy(() -> calculator.calculate(SplitType.SHARES, new BigDecimal("10"), users(1)))
                .isInstanceOf(InvalidSplitException.class)
                .hasMessageContaining("not supported");
    }

    @Test
    void refusesTwoStrategiesForTheSameType() {
        assertThatThrownBy(() -> new SplitCalculator(List.of(new EqualSplitStrategy(), new EqualSplitStrategy())))
                .isInstanceOf(IllegalStateException.class);
    }
}
