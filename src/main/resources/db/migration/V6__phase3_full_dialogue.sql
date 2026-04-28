CREATE TABLE IF NOT EXISTS wechat_conversation_state (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE REFERENCES user_profile(id),
    state VARCHAR(32) NOT NULL,
    pending_intent VARCHAR(32),
    pending_task_hint VARCHAR(200),
    pending_actual_duration_minutes INTEGER,
    pending_defer_minutes INTEGER,
    expires_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE IF NOT EXISTS wechat_disambiguation_candidate (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES user_profile(id),
    candidate_order INTEGER NOT NULL,
    task_id BIGINT NOT NULL REFERENCES task_plan(id),
    task_title_snapshot VARCHAR(200) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_wechat_disambiguation_candidate_user
    ON wechat_disambiguation_candidate (user_id, candidate_order);
