CREATE TABLE IF NOT EXISTS command_inbox (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES user_profile(id),
    wechat_id VARCHAR(128) NOT NULL,
    external_message_id VARCHAR(128),
    message_fingerprint VARCHAR(128) NOT NULL,
    command_type VARCHAR(32) NOT NULL,
    bucket_start TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_command_inbox_external
    ON command_inbox (wechat_id, external_message_id)
    WHERE external_message_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_command_inbox_fingerprint_bucket
    ON command_inbox (wechat_id, message_fingerprint, bucket_start);

CREATE TABLE IF NOT EXISTS wechat_session_context (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE REFERENCES user_profile(id),
    last_task_title VARCHAR(200) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);
