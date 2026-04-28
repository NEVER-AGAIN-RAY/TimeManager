ALTER TABLE task_plan
    ADD COLUMN IF NOT EXISTS deadline TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS movable BOOLEAN NOT NULL DEFAULT TRUE;

CREATE TABLE IF NOT EXISTS fixed_schedule (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES user_profile(id),
    title VARCHAR(200) NOT NULL,
    start_time TIMESTAMPTZ NOT NULL,
    end_time TIMESTAMPTZ NOT NULL,
    fixed_type VARCHAR(32) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_fixed_schedule_time CHECK (end_time > start_time)
);

CREATE INDEX IF NOT EXISTS idx_fixed_schedule_user_time
    ON fixed_schedule (user_id, start_time, end_time);
