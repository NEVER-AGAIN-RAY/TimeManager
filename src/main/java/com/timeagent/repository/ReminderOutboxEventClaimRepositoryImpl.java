package com.timeagent.repository;

import com.timeagent.domain.entity.ReminderOutboxEventEntity;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ReminderOutboxEventClaimRepositoryImpl implements ReminderOutboxEventClaimRepository {

    private final org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    @Override
    public List<ReminderOutboxEventEntity> claimDispatchableEvents(OffsetDateTime now, int batchSize) {
        String sql =
                """
                WITH claim AS (
                    SELECT id
                    FROM reminder_outbox_event
                    WHERE status IN ('PENDING', 'RETRY')
                      AND (next_retry_at IS NULL OR next_retry_at <= ?)
                    ORDER BY created_at ASC
                    LIMIT ?
                    FOR UPDATE SKIP LOCKED
                )
                UPDATE reminder_outbox_event e
                SET status = 'PROCESSING',
                    updated_at = ?
                FROM claim
                WHERE e.id = claim.id
                RETURNING e.*
                """;
        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> {
                    ReminderOutboxEventEntity event = new ReminderOutboxEventEntity();
                    event.setId(rs.getLong("id"));
                    event.setTaskId(rs.getLong("task_id"));
                    event.setWechatId(rs.getString("wechat_id"));
                    event.setStage(com.timeagent.domain.enums.ReminderStage.valueOf(rs.getString("stage")));
                    event.setDedupKey(rs.getString("dedup_key"));
                    event.setMessageBody(rs.getString("message_body"));
                    event.setStatus(com.timeagent.domain.enums.ReminderOutboxStatus.valueOf(rs.getString("status")));
                    event.setAttemptCount(rs.getInt("attempt_count"));
                    event.setNextRetryAt(rs.getObject("next_retry_at", OffsetDateTime.class));
                    event.setLastErrorMessage(rs.getString("last_error_message"));
                    event.setSentAt(rs.getObject("sent_at", OffsetDateTime.class));
                    event.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                    event.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
                    return event;
                },
                java.sql.Timestamp.from(now.toInstant()),
                batchSize,
                java.sql.Timestamp.from(now.toInstant()));
    }
}
