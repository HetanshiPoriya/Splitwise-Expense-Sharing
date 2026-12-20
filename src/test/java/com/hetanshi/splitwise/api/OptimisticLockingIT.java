package com.hetanshi.splitwise.api;

import com.hetanshi.splitwise.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

/** Two people editing the same expense: one edit must win, the other must get 409, never a silent overwrite. */
class OptimisticLockingIT extends IntegrationTest {

    @Test
    void editWithAnOldVersionIsRejected() {
        TestUser a = register("A");
        TestUser b = register("B");
        long groupId = createGroup("Locking", a, b);
        JsonNode expense = addEqualExpense(groupId, "Dinner", "100", a, a, b).body();
        long id = expense.get("id").asLong();
        long version = expense.get("version").asLong();

        assertThat(edit(id, "First edit", version, a, b).status()).isEqualTo(200);

        Response stale = edit(id, "Second edit, based on the old version", version, a, b);
        assertThat(stale.status()).isEqualTo(409);
        assertThat(get("/api/expenses/" + id, a.token()).body().get("description").asString()).isEqualTo("First edit");
    }

    @Test
    void twoEditsAtTheSameTimeOneWinsOneGets409() throws Exception {
        TestUser a = register("A");
        TestUser b = register("B");
        long groupId = createGroup("Race", a, b);
        JsonNode expense = addEqualExpense(groupId, "Dinner", "100", a, a, b).body();
        long id = expense.get("id").asLong();
        long version = expense.get("version").asLong();

        // Both edits are based on the same version and are released at the same moment.
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        List<Future<Response>> results = new ArrayList<>();
        for (String text : List.of("Edit by tab 1", "Edit by tab 2")) {
            Callable<Response> task = () -> {
                start.await();
                return edit(id, text, version, a, b);
            };
            results.add(pool.submit(task));
        }
        start.countDown();
        List<Integer> statuses = new ArrayList<>();
        for (Future<Response> f : results) {
            statuses.add(f.get().status());
        }
        pool.shutdown();

        assertThat(statuses).containsExactlyInAnyOrder(200, 409);
        assertThat(get("/api/expenses/" + id, a.token()).body().get("version").asLong()).isEqualTo(version + 1);
    }

    private Response edit(long expenseId, String description, long version, TestUser payer, TestUser other) {
        return call(HttpMethod.PUT, "/api/expenses/" + expenseId, Map.of(
                "description", description,
                "amount", 100,
                "paidBy", payer.id(),
                "splitType", "EQUAL",
                "expenseDate", "2026-12-20",
                "splits", List.of(Map.of("userId", payer.id()), Map.of("userId", other.id())),
                "version", version), payer.token());
    }
}
