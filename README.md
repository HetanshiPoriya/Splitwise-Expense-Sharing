# Splitwise-Style Expense Sharing API

A REST API that lets friends create groups, add shared expenses, see who owes whom, and settle up with the fewest payments.

**Stack:** Java 21 · Spring Boot 4 · Spring Security + JWT · Spring Data JPA · PostgreSQL · Flyway · Testcontainers · Docker

## Features

- Register and log in; stateless JWT authentication, passwords stored as BCrypt hashes
- Groups: create, list mine, add members by email, remove members (only when their balance is 0)
- Expenses with four split types: **EQUAL, EXACT, PERCENTAGE, SHARES**, accurate to the paisa
- Edit and delete expenses (only whoever added or paid it), protected by optimistic locking
- Group balances: everyone's net position, always adding up to 0
- **Debt simplification:** the fewest practical payments that settle a group
- Settlements: record payments; they can't overpay
- My summary: what I'm owed and what I owe, across all my groups
- Paginated expense lists, Swagger UI, consistent JSON errors

## Configuration (`.env`)

Passwords and secrets are never stored in this repository. They live in a `.env` file, which git ignores:

```bash
cp .env.example .env            # Windows: copy .env.example .env
```

Then open `.env` and set your own `DB_PASSWORD` and `JWT_SECRET`. The app and Docker Compose both read this file; real environment variables override it.

| Variable | Default | Meaning |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/splitwise` | JDBC URL |
| `DB_USER` | `splitwise` | Database user |
| `DB_PASSWORD` | *(none, required)* | Database password |
| `JWT_SECRET` | *(random per start)* | HMAC key, at least 32 characters. Set it so tokens survive restarts |
| `JWT_EXPIRATION_MINUTES` | `60` | Token lifetime |

## Quick start (Docker)

```bash
docker compose up --build
```

Open **http://localhost:8080/swagger-ui.html**, call `POST /api/auth/register`, copy the `token`, click **Authorize** and paste it. Every endpoint can then be tried from the browser.

## Running without Docker

**Requirements:** Java 21+ and PostgreSQL. Maven isn't needed; the project includes the Maven Wrapper.

1. Create the database once, in `psql` as the `postgres` user, with the same password you put in `.env`:
   ```sql
   CREATE USER splitwise WITH PASSWORD '<your DB_PASSWORD>';
   CREATE DATABASE splitwise OWNER splitwise;
   ```
2. Run the app (Flyway creates the tables on startup):
   ```bash
   ./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
   ```
3. Run the tests:
   ```bash
   ./mvnw test      # unit tests, no Docker needed
   ./mvnw verify    # unit + integration tests (needs Docker for Testcontainers)
   ```

## Architecture

```mermaid
flowchart TD
    C[Client: Swagger UI / Postman / frontend] -->|JSON + Authorization: Bearer JWT| F
    subgraph App[Spring Boot application]
        F[JwtAuthFilter: token to SecurityContext] --> CT
        CT[Controllers: HTTP, @Valid DTOs] --> S
        S[Services: business rules, @Transactional, membership checks] --> R
        S --> SC[SplitCalculator + 4 SplitStrategy classes]
        S --> DS[DebtSimplifier: two heaps]
        R[Repositories: Spring Data JPA + native balance SQL]
        EH[GlobalExceptionHandler: every error as the same JSON]
    end
    R --> DB[(PostgreSQL, schema by Flyway)]
```

| Layer | Does | Doesn't |
|---|---|---|
| Controller | Receives HTTP, validates the DTO, calls a service | Contain business logic |
| Service | Business rules, calculations, transactions, permission checks | Know about HTTP |
| Repository | Reads and writes the database | Contain logic |
| Entity | Maps Java objects to tables | Get returned from the API (DTOs are) |

The code is **packaged by feature** (`auth`, `user`, `group`, `expense`, `balance`, `settlement`, `security`, `config`, `common`), so everything about one feature lives together.

### Database

```
users ──< group_members >── groups
  │                            │
  ├── paid_by / created_by ──< expenses ──< expense_splits >── users
  │                            │
  └── from_user / to_user ──< settlements
```

Four Flyway migrations build the schema: users and groups (V1), expenses and splits (V2), password hashes (V3), settlements (V4).

## API

All endpoints except register and login need `Authorization: Bearer <token>`.

| Method | Endpoint | Description | Who |
|---|---|---|---|
| POST | `/api/auth/register` | Create an account, returns a token | anyone |
| POST | `/api/auth/login` | Log in, returns a token | anyone |
| GET | `/api/users/me` | My profile | logged in |
| GET | `/api/users/me/summary` | What I'm owed and owe, in total and per group | logged in |
| POST | `/api/groups` | Create a group; I become its first member | logged in |
| GET | `/api/groups` | My groups | logged in |
| GET | `/api/groups/{id}` | Group details and members | member |
| POST | `/api/groups/{id}/members` | Add a member by email | member |
| DELETE | `/api/groups/{id}/members/{userId}` | Leave, or (creator) remove a member; their balance must be 0 | member |
| POST | `/api/groups/{id}/expenses` | Add an expense | member |
| GET | `/api/groups/{id}/expenses?page=0&size=20` | Expenses, newest first, paginated (max size 100) | member |
| GET | `/api/expenses/{id}` | One expense | member |
| PUT | `/api/expenses/{id}` | Edit an expense (send the `version` you read) | who added or paid it |
| DELETE | `/api/expenses/{id}` | Delete an expense | who added or paid it |
| GET | `/api/groups/{id}/balances` | Net balance of every member | member |
| GET | `/api/groups/{id}/simplify` | Fewest payments that settle the group | member |
| POST | `/api/groups/{id}/settlements` | Record a payment you made or received | member |
| GET | `/api/groups/{id}/settlements` | Payment history | member |

### Example: a Goa trip

Four friends. Hotel ₹4000 paid by You, Dinner ₹1200 by Riya, Cab ₹800 by Aman, all split equally:

```http
POST /api/groups/1/expenses
Authorization: Bearer <token>

{
  "description": "Hotel", "amount": 4000, "paidBy": 1,
  "splitType": "EQUAL", "expenseDate": "2026-12-20",
  "splits": [ {"userId": 1}, {"userId": 2}, {"userId": 3}, {"userId": 4} ]
}
```

```json
GET /api/groups/1/balances
[ {"name": "You",  "net":  2500.00},
  {"name": "Riya", "net":  -300.00},
  {"name": "Aman", "net":  -700.00},
  {"name": "Neel", "net": -1500.00} ]

GET /api/groups/1/simplify
[ {"fromUserName": "Neel", "toUserName": "You", "amount": 1500.00},
  {"fromUserName": "Aman", "toUserName": "You", "amount":  700.00},
  {"fromUserName": "Riya", "toUserName": "You", "amount":  300.00} ]
```

Recording those three payments with `POST /settlements` brings every balance to 0.

### Split types

| `splitType` | `value` means | Rule | ₹1200 example |
|---|---|---|---|
| `EQUAL` | not used | at least 1 person | 400 / 400 / 400 |
| `EXACT` | amount in ₹ | must add up to the total | 500 / 400 / 300 |
| `PERCENTAGE` | percent | must add up to 100 | 50 / 30 / 20 % → 600 / 360 / 240 |
| `SHARES` | number of shares | each more than 0 | 2 : 1 : 1 → 600 / 300 / 300 |

### Errors

Every error has the same shape:

```json
{ "timestamp": "2026-12-20T15:30:00Z", "status": 400, "error": "INVALID_SPLIT",
  "message": "Percentages must add up to 100 (got 90)" }
```

| Status | When |
|---|---|
| 400 | Invalid fields (`fieldErrors` lists each), malformed JSON, invalid split, bad payment |
| 401 | No token, invalid or expired token, wrong email or password |
| 403 | Not a member of the group, or not allowed to change that expense or member |
| 404 | User, group or expense not found |
| 409 | Email taken, already a member, removing someone with a balance, or an expense edited by someone else |

## Design decisions

- **Money is `BigDecimal`, never `double`** (`0.1 + 0.2` isn't `0.3` in floating point). Splits are worked out in whole paise; leftover paise are handed out one at a time (largest remainder), so the shares always add up to exactly the total: ₹100 / 3 = 33.34 + 33.33 + 33.33.
- **Strategy pattern for split types.** Each type is one `SplitStrategy` class; Spring hands all of them to `SplitCalculator`. A new split type is one new class and nothing else changes (Open/Closed Principle).
- **Balances are calculated, not stored.** One SQL query with `GROUP BY` works out every net from expenses, splits and settlements, so editing or deleting an expense can never leave balances out of sync. A cache could be added if groups became huge.
- **Debt simplification is greedy, with two max-heaps.** The biggest debtor pays the biggest creditor, repeatedly. Each payment fully settles at least one person, so there are at most n − 1 payments, in O(n log n). The true minimum is NP-hard (related to subset-sum), so greedy is the practical choice.
- **Optimistic locking on expenses.** `@Version` turns every update into `... WHERE version = ?`. A stale or simultaneous edit gets 409 instead of silently overwriting someone else's change.
- **A pessimistic lock for settlements.** Checking "not more than owed" and saving the payment happen while the group row is locked (`SELECT ... FOR UPDATE`), so two payments at the same moment can't both slip through.
- **Stateless JWT.** No server sessions; each request carries a signed token with the user id and expiry. Authentication (who are you) happens in the filter chain; authorization (may you touch this group) happens in the services, because it depends on data.
- **Flyway owns the schema.** Hibernate only validates (`ddl-auto: validate`), so every schema change is a reviewed, versioned SQL file.
- **DTOs, not entities, in the API**, so the database model can change without breaking clients, and nothing like a password hash can leak.
- **Pagination in two steps.** First a page of ids with `LIMIT`, then those expenses with their splits. Fetching a collection in a paged query would make Hibernate page in memory.
- **Testcontainers instead of H2.** Integration tests run against real PostgreSQL, because the balance query is native SQL and the locking relies on Postgres behaviour.

## Tests

- **47 unit tests:** every split strategy, rounding edge cases, randomized property tests (2,000 random splits always add up; 3,000 random groups always settle to exactly 0 with at most n − 1 payments), JWT creation, expiry and tampering.
- **11 integration tests** (Testcontainers + PostgreSQL 18): the full flow from registering to everyone being settled, all split types together, 401/403 rules, and two simultaneous edits where exactly one wins and the other gets 409.
