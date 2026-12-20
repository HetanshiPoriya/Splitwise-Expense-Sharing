package com.hetanshi.splitwise.balance;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Turns net balances into a short list of payments that settles everyone.
 *
 * Greedy algorithm with two max-heaps:
 *   creditors: people who are owed money (net > 0), biggest first
 *   debtors:   people who owe money (net < 0), biggest debt first
 *   repeat: the biggest debtor pays the biggest creditor min(debt, credit);
 *           whoever still has something left goes back into their heap.
 *
 * Each payment fully settles at least one person, so for n people there are
 * at most n - 1 payments. Time: O(n log n) because of the heaps.
 *
 * Finding the absolute minimum number of payments is NP-hard (it's related to
 * subset-sum: you'd look for groups of people whose balances cancel out exactly).
 * The greedy approach is the standard practical choice.
 *
 * Worked example. Net: A -500, B -300, C +600, D +200
 *   1. C(600) and A(500): A pays C 500. C has 100 left.
 *   2. D(200) and B(300): B pays D 200. B has 100 left.
 *   3. C(100) and B(100): B pays C 100. Done: 3 payments.
 */
@Component
public class DebtSimplifier {

    /** A person and how much they're owed (creditors) or owe (debtors), always positive. */
    private record Entry(Long userId, BigDecimal amount) {
    }

    // Biggest amount first; on a tie, the smaller user id first, so the result is always the same.
    private static final Comparator<Entry> LARGEST_FIRST =
            Comparator.comparing(Entry::amount).reversed().thenComparing(Entry::userId);

    public List<Payment> simplify(Map<Long, BigDecimal> netBalances) {
        BigDecimal total = netBalances.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.signum() != 0) {
            throw new IllegalArgumentException("Net balances must add up to 0, got " + total);
        }

        PriorityQueue<Entry> creditors = new PriorityQueue<>(LARGEST_FIRST);
        PriorityQueue<Entry> debtors = new PriorityQueue<>(LARGEST_FIRST);
        netBalances.forEach((userId, net) -> {
            if (net.signum() > 0) {
                creditors.add(new Entry(userId, net));
            } else if (net.signum() < 0) {
                debtors.add(new Entry(userId, net.negate()));
            }
        });

        List<Payment> payments = new ArrayList<>();
        while (!creditors.isEmpty() && !debtors.isEmpty()) {
            Entry creditor = creditors.poll();
            Entry debtor = debtors.poll();

            BigDecimal pay = creditor.amount().min(debtor.amount());
            payments.add(new Payment(debtor.userId(), creditor.userId(), pay));

            BigDecimal creditLeft = creditor.amount().subtract(pay);
            BigDecimal debtLeft = debtor.amount().subtract(pay);
            if (creditLeft.signum() > 0) {
                creditors.add(new Entry(creditor.userId(), creditLeft));
            }
            if (debtLeft.signum() > 0) {
                debtors.add(new Entry(debtor.userId(), debtLeft));
            }
        }
        return payments;
    }
}
