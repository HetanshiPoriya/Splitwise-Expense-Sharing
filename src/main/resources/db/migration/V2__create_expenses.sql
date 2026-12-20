-- Expenses and how each one is split between members.

CREATE TABLE expenses (
    id            BIGSERIAL     PRIMARY KEY,
    group_id      BIGINT        NOT NULL REFERENCES groups(id) ON DELETE CASCADE,
    paid_by       BIGINT        NOT NULL REFERENCES users(id),
    created_by    BIGINT        NOT NULL REFERENCES users(id),
    description   VARCHAR(255)  NOT NULL,
    amount        NUMERIC(12,2) NOT NULL CHECK (amount > 0),
    split_type    VARCHAR(20)   NOT NULL,   -- EQUAL | EXACT | PERCENTAGE | SHARES
    category      VARCHAR(30),
    expense_date  DATE          NOT NULL,
    created_at    TIMESTAMP     NOT NULL DEFAULT now(),
    version       BIGINT        NOT NULL DEFAULT 0     -- used for optimistic locking later
);

CREATE TABLE expense_splits (
    id           BIGSERIAL     PRIMARY KEY,
    expense_id   BIGINT        NOT NULL REFERENCES expenses(id) ON DELETE CASCADE,
    user_id      BIGINT        NOT NULL REFERENCES users(id),
    amount_owed  NUMERIC(12,2) NOT NULL CHECK (amount_owed >= 0),
    UNIQUE (expense_id, user_id)
);

CREATE INDEX idx_expenses_group ON expenses(group_id);
CREATE INDEX idx_splits_user    ON expense_splits(user_id);
