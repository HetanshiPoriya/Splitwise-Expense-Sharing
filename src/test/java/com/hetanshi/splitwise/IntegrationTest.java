package com.hetanshi.splitwise;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Base class for integration tests: the whole app on a random port, talking to a real
 * PostgreSQL 18 in a Docker container (Testcontainers). Flyway runs the real migrations.
 *
 * Why not an in-memory H2 database? Our balance query is native PostgreSQL SQL and we
 * rely on Postgres behaviour (constraints, row locks), so we test against the real thing.
 *
 * The container is started once and shared by every test class (a "singleton container"),
 * which keeps the tests fast. Tests don't clean up; each one registers users with unique
 * emails, so they can't interfere with each other.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class IntegrationTest {

    // @ServiceConnection: Spring Boot points the datasource at this container automatically.
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");

    static {
        POSTGRES.start();
    }

    @Value("${local.server.port}")
    private int port;

    /** Status code plus parsed JSON body (null when there's no body). */
    protected record Response(int status, JsonNode body) {
    }

    /** A registered user: their id and token. */
    protected record TestUser(Long id, String name, String email, String token) {
    }

    private RestClient client() {
        return RestClient.builder().baseUrl("http://localhost:" + port).build();
    }

    protected Response call(HttpMethod method, String path, Object body, String token) {
        RestClient.RequestBodySpec request = client().method(method).uri(path)
                .contentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            request.body(body);
        }
        return request.exchange((req, res) -> {
            int status = res.getStatusCode().value();
            JsonNode json = status == 204 ? null : res.bodyTo(JsonNode.class);
            return new Response(status, json);
        });
    }

    protected Response get(String path, String token) {
        return call(HttpMethod.GET, path, null, token);
    }

    protected Response post(String path, Object body, String token) {
        return call(HttpMethod.POST, path, body, token);
    }

    protected TestUser register(String name) {
        String email = name.toLowerCase() + "-" + UUID.randomUUID() + "@test.com";
        Response r = post("/api/auth/register", Map.of("name", name, "email", email, "password", "password123"), null);
        if (r.status() != 201) {
            throw new IllegalStateException("register failed: " + r);
        }
        return new TestUser(r.body().get("user").get("id").asLong(), name, email, r.body().get("token").asString());
    }

    /** Creates a group owned by the first user, with all the others added as members. */
    protected long createGroup(String name, TestUser owner, TestUser... members) {
        Response g = post("/api/groups", Map.of("name", name), owner.token());
        long groupId = g.body().get("id").asLong();
        for (TestUser m : members) {
            post("/api/groups/" + groupId + "/members", Map.of("email", m.email()), owner.token());
        }
        return groupId;
    }

    /** An EQUAL expense paid by payer, split between the given people. */
    protected Response addEqualExpense(long groupId, String description, String amount, TestUser payer,
                                       TestUser... between) {
        List<Map<String, Object>> splits = java.util.Arrays.stream(between)
                .map(u -> Map.<String, Object>of("userId", u.id()))
                .toList();
        return post("/api/groups/" + groupId + "/expenses", Map.of(
                "description", description,
                "amount", new java.math.BigDecimal(amount),
                "paidBy", payer.id(),
                "splitType", "EQUAL",
                "expenseDate", "2026-12-20",
                "splits", splits), payer.token());
    }
}
