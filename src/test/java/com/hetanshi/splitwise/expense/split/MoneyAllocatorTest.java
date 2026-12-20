package com.hetanshi.splitwise.expense.split;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

class MoneyAllocatorTest {

    private static List<BigDecimal> weights(String... values) {
        return Arrays.stream(values).map(BigDecimal::new).toList();
    }

    private static BigDecimal sum(List<BigDecimal> amounts) {
        return amounts.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Test
    void equalWeightsGiveLeftoverPaiseToTheFirstPeople() {
        assertThat(MoneyAllocator.allocate(new BigDecimal("100.00"), weights("1", "1", "1")))
                .containsExactly(new BigDecimal("33.34"), new BigDecimal("33.33"), new BigDecimal("33.33"));
    }

    @Test
    void leftoverGoesToWhoeverLostMostToRounding() {
        // 10.00 split 1:1:1:3 -> exact 1.6666, 1.6666, 1.6666, 5.00
        // three paise are left over and go to the three people who lost 0.66 each
        assertThat(MoneyAllocator.allocate(new BigDecimal("10.00"), weights("1", "1", "1", "3")))
                .containsExactly(new BigDecimal("1.67"), new BigDecimal("1.67"), new BigDecimal("1.66"),
                        new BigDecimal("5.00"));
    }

    @Test
    void zeroWeightGetsNothing() {
        assertThat(MoneyAllocator.allocate(new BigDecimal("50"), weights("0", "1")))
                .containsExactly(new BigDecimal("0.00"), new BigDecimal("50.00"));
    }

    @ParameterizedTest
    @CsvSource({
            "100.00, 1;1;1",
            "0.05, 1;1;1;1;1;1",
            "999.99, 33.33;33.33;33.34",
            "1234567.89, 3;7;11;13",
            "0.01, 1;1;1",
            "10.01, 2;1",
    })
    void alwaysAddsUpToTheTotal(String total, String weightList) {
        BigDecimal amount = new BigDecimal(total);
        List<BigDecimal> result = MoneyAllocator.allocate(amount, weights(weightList.split(";")));
        assertThat(sum(result)).isEqualByComparingTo(amount);
    }

    /** Property-style test: random totals and weights, the parts must always add up. */
    @Test
    void randomInputsAlwaysAddUp() {
        Random random = new Random(42);
        for (int run = 0; run < 2_000; run++) {
            BigDecimal total = BigDecimal.valueOf(1 + random.nextInt(10_000_000), 2);
            int people = 1 + random.nextInt(12);
            List<BigDecimal> w = random.ints(people, 1, 500).mapToObj(BigDecimal::valueOf).toList();

            List<BigDecimal> result = MoneyAllocator.allocate(total, w);

            assertThat(sum(result)).as("total %s weights %s", total, w).isEqualByComparingTo(total);
            assertThat(result).allMatch(a -> a.signum() >= 0 && a.scale() == 2);
        }
    }
}
