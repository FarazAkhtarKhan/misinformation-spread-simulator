-- Misinformation Spread Simulator: SQLite schema
-- Executed by DBConnection.initSchema() every time the app starts (IF NOT EXISTS makes it safe).

CREATE TABLE IF NOT EXISTS people (
    id        INTEGER PRIMARY KEY,
    name      TEXT    NOT NULL,
    community INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS friendships (
    person_a INTEGER NOT NULL,
    person_b INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS simulations (
    id             INTEGER PRIMARY KEY,
    source_id      INTEGER NOT NULL,
    k_blocked      INTEGER NOT NULL,
    strategy       TEXT    NOT NULL,
    people_reached INTEGER NOT NULL,
    hops           INTEGER NOT NULL,
    largest_group  INTEGER NOT NULL,
    created_at     TEXT    NOT NULL,
    network        TEXT    NOT NULL DEFAULT 'full'   -- 'demo' (12 people) or 'full' (300 people)
);
