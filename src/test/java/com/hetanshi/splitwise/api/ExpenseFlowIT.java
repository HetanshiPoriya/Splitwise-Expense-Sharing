package com.hetanshi.splitwise.api;

import com.hetanshi.splitwise.IntegrationTest;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The whole story end to end:
 * register -> group -> expenses -> balances -> simplify -> settle -> everyone at 0.
 */
class ExpenseFlowIT extends IntegrationTest {

    @Test
    void goaTripFromExpensesToFullySettled() {
        TestUser you = register("You");
        TestUser riya = register("Riya");
        TestUser aman = register("Aman");
        TestUser neel = register("Neel");
        long groupId = createGroup("Goa trip", you, riya, aman, neel);

        assertThat(addEqualExpense(groupId, "Hotel", "4000", you, you, riya, aman, neel).status()).isEqualTo(201);
        assertThat(addEqualExpense(groupId, "Dinner", "1200", riya, you, riya, aman, neel).status()).isEqualTo(201);
        assertThat(addEqualExpense(groupId, "Cab", "800", aman, you, riya, aman, neel).status()).isEqualTo(201);

        // Balances match the worked example
        Map<Long, BigDecimal> balances = balances(groupId, you.token());
        assertThat(balances.get(you.id())).isEqualByComparingTo("2500");
        assertThat(balances.get(riya.id())).isEqualByComparingTo("-300");
        assertThat(balances.get(aman.id())).isEqualByComparingTo("-700");
        assertThat(balances.get(neel.id())).isEqualByComparingTo("-1500");
        assertThat(sum(balances)).isEqualByComparingTo("0");

        // Simplify: 3 payments, all to You
        JsonNode plan = get("/api/groups/" + groupId + "/simplify", you.token()).body();
        assertThat(plan.size()).isEqualTo(3);

        // Each debtor records the payment they make
        Map<Long, TestUser> byId = Map.of(you.id(), you, riya.id(), riya, aman.id(), aman, neel.id(), neel);
        for (JsonNode payment : plan) {
            TestUser payer = byId.get(payment.get("fromUserId").asLong());
            Response r = post("/api/groups/" + groupId + "/settlements", Map.of(
                    "fromUser", payment.get("fromUserId").asLong(),
                    "toUser", payment.get("toUserId").asLong(),
                    "amount", payment.get("amount").decimalValue()), payer.token());
            assertThat(r.status()).isEqualTo(201);
        }

        // Everyone is at exactly 0, and there's nothing left to simplify
        assertThat(balances(groupId, you.token()).values()).allMatch(b -> b.signum() == 0);
        assertThat(get("/api/groups/" + groupId + "/simplify", you.token()).body().size()).isZero();
        assertThat(get("/api/groups/" + groupId + "/settlements", you.token()).body().size()).isEqualTo(3);

        JsonNode summary = get("/api/users/me/summary", you.token()).body();
        assertThat(summary.get("net").decimalValue()).isEqualByComparingTo("0");
    }

    @Test
    void allSplitTypesKeepTheGroupBalanced() {
        TestUser a = register("A");
        TestUser b = register("B");
        TestUser c = register("C");
        long groupId = createGroup("Mixed", a, b, c);

        post("/api/groups/" + groupId + "/expenses", expense(a, "100.00", "EQUAL", c, null, b, null, a, null), a.token());
        post("/api/groups/" + groupId + "/expenses", expense(b, "1200", "PERCENTAGE", a, 50, b, 30, c, 20), b.token());
        post("/api/groups/" + groupId + "/expenses", expense(c, "999.99", "SHARES", a, 2, b, 1, c, 1), c.token());
        post("/api/groups/" + groupId + "/expenses", expense(a, "450", "EXACT", a, 100, b, 150, c, 200), a.token());

        Map<Long, BigDecimal> balances = balances(groupId, a.token());
        assertThat(sum(balances)).isEqualByComparingTo("0");

        // Every expense's splits add up to its amount
        JsonNode expenses = get("/api/groups/" + groupId + "/expenses", a.token()).body().get("content");
        assertThat(expenses.size()).isEqualTo(4);
        for (JsonNode e : expenses) {
            BigDecimal splitSum = BigDecimal.ZERO;
            for (JsonNode s : e.get("splits")) {
                splitSum = splitSum.add(s.get("amountOwed").decimalValue());
            }
            assertThat(splitSum).isEqualByComparingTo(e.get("amount").decimalValue());
        }
    }

    @Test
    void invalidSplitIsRejectedAndNothingIsSaved() {
        TestUser a = register("A");
        TestUser b = register("B");
        long groupId = createGroup("Bad split", a, b);

        Response r = post("/api/groups/" + groupId + "/expenses",
                expense(a, "1200", "PERCENTAGE", a, 50, b, 40, null, null), a.token());

        assertThat(r.status()).isEqualTo(400);
        assertThat(r.body().get("error").asString()).isEqualTo("INVALID_SPLIT");
        assertThat(r.body().get("message").asString()).isEqualTo("Percentages must add up to 100 (got 90)");
        assertThat(get("/api/groups/" + groupId + "/expenses", a.token()).body().get("totalElements").asLong()).isZero();
    }

    /** expense(payer, amount, type, user1, value1, user2, value2, ...); null users are skipped. */
    private static Map<String, Object> expense(TestUser payer, String amount, String type, Object... userValuePairs) {
        java.util.List<Map<String, Object>> splits = new java.util.ArrayList<>();
        for (int i = 0; i < userValuePairs.length; i += 2) {
            TestUser u = (TestUser) userValuePairs[i];
            if (u == null) {
                continue;
            }
            Map<String, Object> split = new HashMap<>();
            split.put("userId", u.id());
            if (userValuePairs[i + 1] != null) {
                split.put("value", userValuePairs[i + 1]);
            }
            splits.add(split);
        }
        return Map.of("description", type + " expense", "amount", new BigDecimal(amount), "paidBy", payer.id(),
                "splitType", type, "expenseDate", "2026-12-20", "splits", splits);
    }

    private Map<Long, BigDecimal> balances(long groupId, String token) {
        Map<Long, BigDecimal> result = new HashMap<>();
        for (JsonNode b : get("/api/groups/" + groupId + "/balances", token).body()) {
            result.put(b.get("userId").asLong(), b.get("net").decimalValue());
        }
        return result;
    }

    private static BigDecimal sum(Map<Long, BigDecimal> balances) {
        return balances.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
