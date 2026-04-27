CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE IF NOT EXISTS user_profile (
    id BIGSERIAL PRIMARY KEY,
    wechat_id VARCHAR(128) NOT NULL UNIQUE,
    display_name VARCHAR(64) NOT NULL,
    time_zone VARCHAR(64) NOT NULL DEFAULT 'Asia/Shanghai',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS task_plan (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES user_profile(id),
    title VARCHAR(200) NOT NULL,
    planned_start_time TIMESTAMPTZ NOT NULL,
    planned_end_time TIMESTAMPTZ NOT NULL,
    planned_duration_minutes INTEGER NOT NULL CHECK (planned_duration_minutes > 0),
    actual_duration_minutes INTEGER,
    priority VARCHAR(16) NOT NULL,
    status VARCHAR(16) NOT NULL,
    buffered BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_task_plan_user_day
    ON task_plan (user_id, planned_start_time);

CREATE TABLE IF NOT EXISTS memory_feedback (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES user_profile(id),
    task_id BIGINT REFERENCES task_plan(id),
    planned_duration_minutes INTEGER NOT NULL CHECK (planned_duration_minutes > 0),
    actual_duration_minutes INTEGER NOT NULL CHECK (actual_duration_minutes > 0),
    efficiency_score NUMERIC(5, 2) NOT NULL,
    note VARCHAR(500),
    embedding vector(1536),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_memory_feedback_user_time
    ON memory_feedback (user_id, created_at DESC);
