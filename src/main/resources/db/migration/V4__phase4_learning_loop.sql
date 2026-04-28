ALTER TABLE user_profile
    ADD COLUMN IF NOT EXISTS efficiency_factor DOUBLE PRECISION NOT NULL DEFAULT 1.0,
    ADD COLUMN IF NOT EXISTS learning_sample_count INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS last_learning_at TIMESTAMPTZ;

CREATE INDEX IF NOT EXISTS idx_memory_feedback_user_created_at
    ON memory_feedback (user_id, created_at DESC);
