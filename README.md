# Splitwise-Style Expense Sharing API

A REST API that lets friends create groups, add shared expenses, and see who owes whom.

**Stack:** Java 21 · Spring Boot 4 · Spring Data JPA · PostgreSQL · Flyway

## Status

| Version | What it adds | Status |
|---|---|---|
| V1 | Users, groups, members, EQUAL split expenses, net balances, error handling | ✅ Done |
| V2 | EXACT / PERCENTAGE / SHARES splits (Strategy pattern) + validation | ✅ Done |
| V3 | Register / login with JWT, group-level authorization | ⏳ Next |
| V4 | Settlements + debt simplification | |
| V5 | Edit/delete with optimistic locking, pagination, Swagger, Testcontainers, Docker | |

## Running locally

**Requirements:** Java 21 or newer and PostgreSQL. Maven is not needed, because the project includes the Maven Wrapper (`mvnw`).

1. Create the database (once), in `psql` as the `postgres` user:
   ```sql
   CREATE USER splitwise WITH PASSWORD 'splitwise';
   CREATE DATABASE splitwise OWNER splitwise;
   ```
   Or, with Docker: `docker compose up -d` starts Postgres on port **5433**. Then set
   `DB_URL=jdbc:postgresql://localhost:5433/splitwise` before running the app.

2. Run the app:
   ```bash
   ./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
   ```
   Flyway creates the tables on startup. The API runs on `http://localhost:8080`.

3. Run the tests:
   ```bash
   ./mvnw test
   ```

Database settings can be overridden with the `DB_URL`, `DB_USER` and `DB_PASSWORD` environment variables.

## API (V1)

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/users` | Create a user (temporary, until registration exists) |
| GET | `/api/users/{id}` | Get a user |
| POST | `/api/groups` | Create a group; the creator becomes its first member |
| GET | `/api/groups/{id}` | Group details and members |
| POST | `/api/groups/{id}/members` | Add a member by email |
| POST | `/api/groups/{id}/expenses` | Add an expense (EQUAL, EXACT, PERCENTAGE or SHARES split) |
| GET | `/api/groups/{id}/expenses` | List a group's expenses, newest first |
| GET | `/api/groups/{id}/balances` | Net balance of every member |

### Example: a Goa trip

```http
POST /api/groups/1/expenses
Content-Type: application/json

{
  "description": "Hotel",
  "amount": 4000,
  "paidBy": 1,
  "createdBy": 1,
  "splitType": "EQUAL",
  "expenseDate": "2026-12-20",
  "splits": [ {"userId": 1}, {"userId": 2}, {"userId": 3}, {"userId": 4} ]
}
```

After Hotel ₹4000 (paid by You), Dinner ₹1200 (Riya) and Cab ₹800 (Aman), all split equally:

```json
GET /api/groups/1/balances
[
  {"userId": 1, "name": "You",  "net":  2500.00},
  {"userId": 2, "name": "Riya", "net":  -300.00},
  {"userId": 3, "name": "Aman", "net":  -700.00},
  {"userId": 4, "name": "Neel", "net": -1500.00}
]
```

A positive `net` means others owe that person; a negative one means they owe others. The nets of a group always add up to 0.

### Split types

Each entry in `splits` has a `userId` and, except for EQUAL, a `value`:

| `splitType` | `value` means | Rule | ₹1200 example |
|---|---|---|---|
| `EQUAL` | not used | at least 1 person | 400 / 400 / 400 |
| `EXACT` | amount in ₹ | amounts must add up to the total | 500 / 400 / 300 |
| `PERCENTAGE` | percent | percentages must add up to 100 | 50% / 30% / 20% → 600 / 360 / 240 |
| `SHARES` | number of shares | each must be more than 0 | 2 : 1 : 1 → 600 / 300 / 300 |

```json
{
  "description": "Dinner", "amount": 1200, "paidBy": 2, "createdBy": 2,
  "splitType": "PERCENTAGE", "expenseDate": "2026-12-20",
  "splits": [ {"userId": 1, "value": 50}, {"userId": 2, "value": 30}, {"userId": 3, "value": 20} ]
}
```

Whatever the type, the shares always add up to exactly the expense amount, to the paisa.

### Errors

Every error has the same JSON shape:

```json
{
  "timestamp": "2026-12-20T15:30:00Z",
  "status": 400,
  "error": "INVALID_SPLIT",
  "message": "The same person appears more than once in the split"
}
```

| Status | When |
|---|---|
| 400 | Invalid fields (`fieldErrors` lists each one), malformed JSON, invalid split |
| 403 | The user is not a member of the group |
| 404 | User or group not found |
| 409 | Email already registered, or user already a member |

## Design notes

- **Package by feature** (`user/`, `group/`, `expense/`, `balance/`) instead of by layer, so each feature's code lives together.
- **Money is `BigDecimal`**, never `double`. Splits are worked out in whole paise and leftover paise are handed out one at a time (the largest-remainder method), so the shares always add up to the exact total (₹100 / 3 = 33.34 + 33.33 + 33.33).
- **Strategy pattern for split types.** Each split type is one class implementing `SplitStrategy`; `SplitCalculator` receives all of them from Spring. Adding a new split type means adding one class and changing nothing else (Open/Closed Principle).
- **Balances are calculated, not stored.** One SQL query with `GROUP BY` computes every member's net from expenses and splits, so balances can never drift out of sync.
- **Flyway owns the schema.** Hibernate runs with `ddl-auto: validate` and only checks that the entities match the tables.
- **An expense and its splits are saved in one transaction.** Either both are saved or neither is.
- **DTOs, not entities, in the API**, so the database model can change without breaking clients.
