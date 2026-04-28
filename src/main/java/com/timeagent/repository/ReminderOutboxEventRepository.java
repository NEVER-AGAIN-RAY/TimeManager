package com.timeagent.repository;

import com.timeagent.domain.entity.ReminderOutboxEventEntity;
import com.timeagent.domain.enums.ReminderOutboxStatus;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;

public interface ReminderOutboxEventRepository
        extends JpaRepository<ReminderOutboxEventEntity, Long>, ReminderOutboxEventClaimRepository {

    boolean existsByDedupKey(String dedupKey);

    @Query(
            """
            select e from ReminderOutboxEventEntity e
            where e.status in :statuses
              and (e.nextRetryAt is null or e.nextRetryAt <= :now)
            order by e.createdAt asc
            """)
    List<ReminderOutboxEventEntity> findDispatchableEvents(
            @Param("statuses") List<ReminderOutboxStatus> statuses,
            @Param("now") OffsetDateTime now);

    @Modifying
    @Query(
            """
            update ReminderOutboxEventEntity e
            set e.status = :nextStatus,
                e.sentAt = :sentAt,
                e.lastErrorMessage = null,
                e.nextRetryAt = null
            where e.id = :id
              and e.status = :expectedStatus
            """)
    int transitionToSent(
            @Param("id") Long id,
            @Param("expectedStatus") ReminderOutboxStatus expectedStatus,
            @Param("nextStatus") ReminderOutboxStatus nextStatus,
            @Param("sentAt") OffsetDateTime sentAt);

    @Modifying
    @Query(
            """
            update ReminderOutboxEventEntity e
            set e.status = :nextStatus,
                e.attemptCount = :attemptCount,
                e.lastErrorMessage = :errorMessage,
                e.nextRetryAt = :nextRetryAt
            where e.id = :id
              and e.status = :expectedStatus
            """)
    int transitionToRetry(
            @Param("id") Long id,
            @Param("expectedStatus") ReminderOutboxStatus expectedStatus,
            @Param("nextStatus") ReminderOutboxStatus nextStatus,
            @Param("attemptCount") Integer attemptCount,
            @Param("errorMessage") String errorMessage,
            @Param("nextRetryAt") OffsetDateTime nextRetryAt);

    @Modifying
    @Query(
            """
            update ReminderOutboxEventEntity e
            set e.status = :nextStatus,
                e.attemptCount = :attemptCount,
                e.lastErrorMessage = :errorMessage,
                e.nextRetryAt = null
            where e.id = :id
              and e.status = :expectedStatus
            """)
    int transitionToDead(
            @Param("id") Long id,
            @Param("expectedStatus") ReminderOutboxStatus expectedStatus,
            @Param("nextStatus") ReminderOutboxStatus nextStatus,
            @Param("attemptCount") Integer attemptCount,
            @Param("errorMessage") String errorMessage);
}
