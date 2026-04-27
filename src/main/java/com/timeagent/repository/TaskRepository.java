package com.timeagent.repository;

import com.timeagent.domain.entity.TaskEntity;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskRepository extends JpaRepository<TaskEntity, Long> {

    List<TaskEntity> findByUserIdAndPlannedStartTimeBetweenOrderByPlannedStartTimeAsc(
            Long userId,
            OffsetDateTime dayStart,
            OffsetDateTime dayEnd);
}
