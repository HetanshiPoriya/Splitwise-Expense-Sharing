package com.hetanshi.splitwise.api;

import com.hetanshi.splitwise.IntegrationTest;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Authentication (who are you?) and authorization (may you do this?) through the real HTTP stack. */
class SecurityIT extends IntegrationTest {

    @Test
    void noTokenGives401() {
        Response r = get("/api/groups", null);
        assertThat(r.status()).isEqualTo(401);
        assertThat(r.body().get("error").asString()).isEqualTo("UNAUTHORIZED");
    }

    @Test
    void invalidTokenGives401() {
        assertThat(get("/api/users/me", "not-a-real-token").status()).isEqualTo(401);
    }

    @Test
    void loginWithTheRightPasswordGivesAWorkingToken() {
        TestUser riya = register("Riya");

        Response login = post("/api/auth/login", Map.of("email", riya.email(), "password", "password123"), null);
        assertThat(login.status()).isEqualTo(200);

        Response me = get("/api/users/me", login.body().get("token").asString());
        assertThat(me.status()).isEqualTo(200);
        assertThat(me.body().get("id").asLong()).isEqualTo(riya.id());
    }

    @Test
    void wrongPasswordGives401() {
        TestUser riya = register("Riya");
        Response r = post("/api/auth/login", Map.of("email", riya.email(), "password", "wrong-password"), null);
        assertThat(r.status()).isEqualTo(401);
    }

    @Test
    void nonMemberGets403OnEverythingInTheGroup() {
        TestUser owner = register("Owner");
        TestUser outsider = register("Outsider");
        long groupId = createGroup("Private", owner);
        String base = "/api/groups/" + groupId;

        assertThat(get(base, outsider.token()).status()).isEqualTo(403);
        assertThat(get(base + "/balances", outsider.token()).status()).isEqualTo(403);
        assertThat(get(base + "/expenses", outsider.token()).status()).isEqualTo(403);
        assertThat(get(base + "/simplify", outsider.token()).status()).isEqualTo(403);
        assertThat(get(base + "/settlements", outsider.token()).status()).isEqualTo(403);
        assertThat(post(base + "/members", Map.of("email", outsider.email()), outsider.token()).status()).isEqualTo(403);
        assertThat(addEqualExpense(groupId, "Sneaky", "10", outsider, outsider).status()).isEqualTo(403);
    }

    @Test
    void memberWithDebtCannotBeRemoved() {
        TestUser owner = register("Owner");
        TestUser friend = register("Friend");
        long groupId = createGroup("Trip", owner, friend);
        addEqualExpense(groupId, "Lunch", "200", owner, owner, friend);

        Response r = call(org.springframework.http.HttpMethod.DELETE,
                "/api/groups/" + groupId + "/members/" + friend.id(), null, owner.token());

        assertThat(r.status()).isEqualTo(409);
    }
}
