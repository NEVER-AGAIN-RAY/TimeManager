package com.timeagent.repository;

import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.domain.enums.TaskStatus;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TaskRepository extends JpaRepository<TaskEntity, Long> {

    List<TaskEntity> findByUserIdAndPlannedStartTimeBetweenOrderByPlannedStartTimeAsc(
            Long userId,
            OffsetDateTime dayStart,
            OffsetDateTime dayEnd);

    List<TaskEntity> findByUserIdAndStatusInOrderByPlannedStartTimeAsc(Long userId, List<TaskStatus> statuses);
    
    List<TaskEntity> findByUserIdAndBufferedTrueAndStatusInOrderByPlannedStartTimeAsc(Long userId, List<TaskStatus> statuses);

    Optional<TaskEntity> findTopByUserIdAndTitleContainingIgnoreCaseAndStatusInOrderByPlannedStartTimeAsc(
            Long userId,
            String title,
            List<TaskStatus> statuses);
    
    List<TaskEntity> findByUserIdAndTitleContainingIgnoreCaseAndStatusInOrderByPlannedStartTimeAsc(
            Long userId,
            String title,
            List<TaskStatus> statuses);

    @Query(
            """
            select t from TaskEntity t
            where t.status in :statuses
              and t.plannedStartTime <= :triggerTime
              and (t.nextReminderAt is null or t.nextReminderAt <= :now)
            order by t.plannedStartTime asc
            """)
    List<TaskEntity> findReminderCandidates(
            @Param("statuses") List<TaskStatus> statuses,
            @Param("triggerTime") OffsetDateTime triggerTime,
            @Param("now") OffsetDateTime now);

    List<TaskEntity> findByUserIdAndTitleIgnoreCaseAndStatusInAndPlannedStartTimeAfterOrderByPlannedStartTimeAsc(
            Long userId,
            String title,
            List<TaskStatus> statuses,
            OffsetDateTime plannedStartTime);

    List<TaskEntity> findByUserIdAndStatusInAndPlannedStartTimeAfterOrderByPlannedStartTimeAsc(
            Long userId,
            List<TaskStatus> statuses,
            OffsetDateTime plannedStartTime);
}
