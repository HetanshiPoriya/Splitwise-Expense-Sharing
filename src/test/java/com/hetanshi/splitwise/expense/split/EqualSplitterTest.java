package com.hetanshi.splitwise.expense.split;

import com.hetanshi.splitwise.common.exception.InvalidSplitException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EqualSplitterTest {

    private final EqualSplitter splitter = new EqualSplitter();

    @Test
    void hundredBetweenThreeGivesTheExtraPaisaToTheFirstPerson() {
        List<SplitResult> result = splitter.split(new BigDecimal("100.00"), List.of(1L, 2L, 3L));

        assertThat(result).extracting(SplitResult::amount)
                .containsExactly(new BigDecimal("33.34"), new BigDecimal("33.33"), new BigDecimal("33.33"));
    }

    @Test
    void evenAmountSplitsExactly() {
        List<SplitResult> result = splitter.split(new BigDecimal("1200"), List.of(1L, 2L, 3L));

        assertThat(result).extracting(SplitResult::amount)
                .containsOnly(new BigDecimal("400.00"));
    }

    @Test
    void keepsTheUserOrder() {
        List<SplitResult> result = splitter.split(new BigDecimal("10"), List.of(7L, 3L, 5L));

        assertThat(result).extracting(SplitResult::userId).containsExactly(7L, 3L, 5L);
    }

    @Test
    void onePaisaBetweenThreePeople() {
        List<SplitResult> result = splitter.split(new BigDecimal("0.01"), List.of(1L, 2L, 3L));

        assertThat(result).extracting(SplitResult::amount)
                .containsExactly(new BigDecimal("0.01"), new BigDecimal("0.00"), new BigDecimal("0.00"));
    }

    /** The most important rule: the shares must always add up to exactly the total. */
    @ParameterizedTest
    @CsvSource({
            "100.00, 3",
            "100.00, 7",
            "0.05, 6",
            "999.99, 4",
            "1234567.89, 11",
            "4000, 4",
            "10.01, 2",
    })
    void sharesAlwaysAddUpToTheTotal(String total, int people) {
        BigDecimal amount = new BigDecimal(total);
        List<Long> users = LongStream.rangeClosed(1, people).boxed().toList();

        List<SplitResult> result = splitter.split(amount, users);

        BigDecimal sum = result.stream().map(SplitResult::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(sum).isEqualByComparingTo(amount);
        assertThat(result).hasSize(people);
        // nobody pays more than one paisa more than anyone else
        BigDecimal max = result.stream().map(SplitResult::amount).max(BigDecimal::compareTo).orElseThrow();
        BigDecimal min = result.stream().map(SplitResult::amount).min(BigDecimal::compareTo).orElseThrow();
        assertThat(max.subtract(min)).isLessThanOrEqualTo(new BigDecimal("0.01"));
    }

    @Test
    void rejectsAnEmptySplit() {
        assertThatThrownBy(() -> splitter.split(new BigDecimal("100"), List.of()))
                .isInstanceOf(InvalidSplitException.class);
    }

    @Test
    void rejectsTheSamePersonTwice() {
        assertThatThrownBy(() -> splitter.split(new BigDecimal("100"), List.of(1L, 2L, 1L)))
                .isInstanceOf(InvalidSplitException.class)
                .hasMessageContaining("more than once");
    }
}
