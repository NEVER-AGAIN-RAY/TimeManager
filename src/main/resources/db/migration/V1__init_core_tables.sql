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
    priority VARCHAR(16) NOT NULL CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    status VARCHAR(16) NOT NULL CHECK (status IN ('PLANNED', 'IN_PROGRESS', 'COMPLETED', 'DEFERRED', 'CANCELLED')),
    buffered BOOLEAN NOT NULL DEFAULT FALSE,
    next_reminder_at TIMESTAMPTZ,
    last_reminder_stage VARCHAR(16),
    reminder_dedup_key VARCHAR(128),
    reminder_attempt_count INTEGER NOT NULL DEFAULT 0 CHECK (reminder_attempt_count >= 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_task_plan_user_day
    ON task_plan (user_id, planned_start_time);

CREATE INDEX IF NOT EXISTS idx_task_plan_reminder_scan
    ON task_plan (status, planned_start_time, planned_end_time);

CREATE UNIQUE INDEX IF NOT EXISTS uq_task_plan_dedup_key
    ON task_plan (reminder_dedup_key)
    WHERE reminder_dedup_key IS NOT NULL;

CREATE TABLE IF NOT EXISTS memory_feedback (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES user_profile(id),
    task_id BIGINT REFERENCES task_plan(id),
    planned_duration_minutes INTEGER NOT NULL CHECK (planned_duration_minutes > 0),
    actual_duration_minutes INTEGER NOT NULL CHECK (actual_duration_minutes > 0),
    efficiency_score DOUBLE PRECISION NOT NULL,
    note VARCHAR(500),
    embedding vector(1536),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_memory_feedback_user_time
    ON memory_feedback (user_id, created_at DESC);
