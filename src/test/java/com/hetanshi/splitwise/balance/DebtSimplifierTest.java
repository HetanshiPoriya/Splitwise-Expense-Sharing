package com.hetanshi.splitwise.balance;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DebtSimplifierTest {

    private static final long A = 1, B = 2, C = 3, D = 4;

    private final DebtSimplifier simplifier = new DebtSimplifier();

    private static Map<Long, BigDecimal> net(Object... pairs) {
        Map<Long, BigDecimal> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put((Long) pairs[i], new BigDecimal((String) pairs[i + 1]));
        }
        return map;
    }

    private static Payment pay(long from, long to, String amount) {
        return new Payment(from, to, new BigDecimal(amount));
    }

    @Test
    void workedExampleFromTheDesign() {
        // A -500, B -300, C +600, D +200
        List<Payment> payments = simplifier.simplify(net(A, "-500", B, "-300", C, "600", D, "200"));

        assertThat(payments).containsExactly(
                pay(A, C, "500"),
                pay(B, D, "200"),
                pay(B, C, "100"));
    }

    @Test
    void goaTrip() {
        // You +2500, Riya -300, Aman -700, Neel -1500
        List<Payment> payments = simplifier.simplify(net(A, "2500.00", B, "-300.00", C, "-700.00", D, "-1500.00"));

        assertThat(payments).containsExactly(
                pay(D, A, "1500.00"),
                pay(C, A, "700.00"),
                pay(B, A, "300.00"));
    }

    @Test
    void nothingToDoWhenEveryoneIsSettled() {
        assertThat(simplifier.simplify(net(A, "0", B, "0"))).isEmpty();
        assertThat(simplifier.simplify(Map.of())).isEmpty();
    }

    @Test
    void refusesBalancesThatDontAddUpToZero() {
        assertThatThrownBy(() -> simplifier.simplify(net(A, "10", B, "-5")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * Property-style test: for many random groups whose balances add up to 0,
     * applying the suggested payments must leave everyone at exactly 0,
     * with at most n - 1 payments, each positive and from a debtor to a creditor.
     */
    @Test
    void randomGroupsAreAlwaysFullySettled() {
        Random random = new Random(7);
        for (int run = 0; run < 3_000; run++) {
            int people = 2 + random.nextInt(15);
            Map<Long, BigDecimal> balances = randomBalances(random, people);

            List<Payment> payments = simplifier.simplify(balances);

            Map<Long, BigDecimal> after = new HashMap<>(balances);
            for (Payment p : payments) {
                assertThat(p.amount().signum()).isPositive();
                assertThat(balances.get(p.fromUserId()).signum()).as("payer must be a debtor").isNegative();
                assertThat(balances.get(p.toUserId()).signum()).as("receiver must be a creditor").isPositive();
                after.merge(p.fromUserId(), p.amount(), BigDecimal::add);
                after.merge(p.toUserId(), p.amount().negate(), BigDecimal::add);
            }
            assertThat(after.values()).allMatch(v -> v.signum() == 0);
            assertThat(payments.size()).isLessThanOrEqualTo(people - 1);
        }
    }

    /** Random balances in paise that add up to exactly 0. */
    private static Map<Long, BigDecimal> randomBalances(Random random, int people) {
        Map<Long, BigDecimal> balances = new LinkedHashMap<>();
        long sum = 0;
        for (long id = 1; id < people; id++) {
            long paise = random.nextInt(2_000_001) - 1_000_000;
            if (random.nextInt(5) == 0) {
                paise = 0;   // some people are already settled
            }
            balances.put(id, BigDecimal.valueOf(paise, 2));
            sum += paise;
        }
        balances.put((long) people, BigDecimal.valueOf(-sum, 2));   // the last one makes it add up to 0
        return balances;
    }
}
