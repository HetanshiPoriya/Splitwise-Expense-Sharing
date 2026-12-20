-- Settlements: real payments between two members ("Neel paid You 1500").
-- They feed into the balance calculation, so balances update automatically.

CREATE TABLE settlements (
    id          BIGSERIAL     PRIMARY KEY,
    group_id    BIGINT        NOT NULL REFERENCES groups(id) ON DELETE CASCADE,
    from_user   BIGINT        NOT NULL REFERENCES users(id),
    to_user     BIGINT        NOT NULL REFERENCES users(id),
    amount      NUMERIC(12,2) NOT NULL CHECK (amount > 0),
    created_by  BIGINT        NOT NULL REFERENCES users(id),
    created_at  TIMESTAMP     NOT NULL DEFAULT now(),
    CHECK (from_user <> to_user)
);

CREATE INDEX idx_settlements_group ON settlements(group_id);
