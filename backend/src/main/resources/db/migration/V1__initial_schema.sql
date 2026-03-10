-- ─────────────────────────────────────────────────────────────────────────────
-- V1__initial_schema.sql  — LifeSync AI database schema
-- ─────────────────────────────────────────────────────────────────────────────

CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- ── Users ─────────────────────────────────────────────────────────────────────
CREATE TABLE users (
    id            UUID        PRIMARY KEY DEFAULT uuid_generate_v4(),
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    first_name    VARCHAR(100) NOT NULL,
    last_name     VARCHAR(100) NOT NULL,
    age           INTEGER,
    gender        VARCHAR(20),
    weight_kg     NUMERIC(5,2),
    height_cm     NUMERIC(5,2),
    enabled       BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_users_email ON users(email);

-- ── Health Metrics ────────────────────────────────────────────────────────────
CREATE TABLE health_metrics (
    id                   UUID        PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id              UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    date                 DATE        NOT NULL,
    sleep_hours          NUMERIC(4,2) NOT NULL DEFAULT 0,
    steps_per_day        INTEGER     NOT NULL DEFAULT 0,
    heart_rate_bpm       INTEGER     NOT NULL DEFAULT 0,
    water_intake_liters  NUMERIC(4,2) NOT NULL DEFAULT 0,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, date)
);

CREATE INDEX idx_health_metrics_user_date ON health_metrics(user_id, date DESC);

-- ── Productivity Metrics ──────────────────────────────────────────────────────
CREATE TABLE productivity_metrics (
    id                  UUID        PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id             UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    date                DATE        NOT NULL,
    focus_time_minutes  INTEGER     NOT NULL DEFAULT 0,
    tasks_completed     INTEGER     NOT NULL DEFAULT 0,
    deep_work_sessions  INTEGER     NOT NULL DEFAULT 0,
    distractions_count  INTEGER     NOT NULL DEFAULT 0,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, date)
);

CREATE INDEX idx_productivity_metrics_user_date ON productivity_metrics(user_id, date DESC);

-- ── Mood Entries ──────────────────────────────────────────────────────────────
CREATE TABLE mood_entries (
    id              UUID        PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id         UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    mood_level      VARCHAR(20) NOT NULL,
    journal_note    TEXT,
    sentiment_score NUMERIC(4,3),
    recorded_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_mood_entries_user_recorded ON mood_entries(user_id, recorded_at DESC);

-- ── Tasks ─────────────────────────────────────────────────────────────────────
CREATE TABLE tasks (
    id           UUID        PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id      UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title        VARCHAR(255) NOT NULL,
    description  TEXT,
    status       VARCHAR(20) NOT NULL DEFAULT 'TODO',
    due_date     TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_tasks_user_status ON tasks(user_id, status);
CREATE INDEX idx_tasks_user_due_date ON tasks(user_id, due_date);

-- ── Score History ─────────────────────────────────────────────────────────────
CREATE TABLE score_history (
    id           UUID        PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id      UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    category     VARCHAR(20) NOT NULL,  -- HEALTH | PRODUCTIVITY | MOOD
    score        INTEGER     NOT NULL,
    score_category VARCHAR(20) NOT NULL,
    computed_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_score_history_user_category ON score_history(user_id, category, computed_at DESC);

-- ── Updated-at trigger ────────────────────────────────────────────────────────
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_users_updated_at
    BEFORE UPDATE ON users
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER trg_tasks_updated_at
    BEFORE UPDATE ON tasks
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();
