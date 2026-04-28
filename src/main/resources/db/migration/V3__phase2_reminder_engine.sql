CREATE TABLE IF NOT EXISTS reminder_failure_log (
    id BIGSERIAL PRIMARY KEY,
    task_id BIGINT NOT NULL REFERENCES task_plan(id),
    stage VARCHAR(16) NOT NULL,
    attempt INTEGER NOT NULL CHECK (attempt > 0),
    error_message VARCHAR(500) NOT NULL,
    failed_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_reminder_failure_log_task_time
    ON reminder_failure_log (task_id, failed_at DESC);
