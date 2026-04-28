-- 1) Outbox: add PROCESSING status for claim-and-dispatch workflow.
ALTER TABLE reminder_outbox_event
    DROP CONSTRAINT IF EXISTS reminder_outbox_event_status_check;

ALTER TABLE reminder_outbox_event
    ADD CONSTRAINT reminder_outbox_event_status_check
    CHECK (status IN ('PENDING', 'PROCESSING', 'SENT', 'RETRY', 'DEAD'));

-- 2) Command inbox: enforce fingerprint-window uniqueness for messages without external ids.
DELETE FROM command_inbox a
USING command_inbox b
WHERE a.id > b.id
  AND a.external_message_id IS NULL
  AND b.external_message_id IS NULL
  AND a.wechat_id = b.wechat_id
  AND a.message_fingerprint = b.message_fingerprint
  AND a.bucket_start = b.bucket_start;

DROP INDEX IF EXISTS idx_command_inbox_fingerprint_bucket;

CREATE UNIQUE INDEX IF NOT EXISTS uq_command_inbox_fingerprint_bucket
    ON command_inbox (wechat_id, message_fingerprint, bucket_start)
    WHERE external_message_id IS NULL;

-- 3) Task plan: optimistic locking column.
ALTER TABLE task_plan
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;
