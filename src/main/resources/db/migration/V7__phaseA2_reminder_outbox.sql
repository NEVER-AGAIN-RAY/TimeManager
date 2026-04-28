CREATE TABLE IF NOT EXISTS reminder_outbox_event (
    id BIGSERIAL PRIMARY KEY,
    task_id BIGINT NOT NULL REFERENCES task_plan(id),
    wechat_id VARCHAR(128) NOT NULL,
    stage VARCHAR(16) NOT NULL,
    dedup_key VARCHAR(128) NOT NULL UNIQUE,
    message_body VARCHAR(1000) NOT NULL,
    status VARCHAR(16) NOT NULL CHECK (status IN ('PENDING', 'SENT', 'RETRY', 'DEAD')),
    attempt_count INTEGER NOT NULL DEFAULT 0 CHECK (attempt_count >= 0),
    next_retry_at TIMESTAMPTZ,
    last_error_message VARCHAR(500),
    sent_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_reminder_outbox_dispatch
    ON reminder_outbox_event (status, next_retry_at, created_at);
