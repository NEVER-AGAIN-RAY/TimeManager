package com.timeagent.repository;

import com.timeagent.domain.entity.FixedScheduleEntity;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FixedScheduleRepository extends JpaRepository<FixedScheduleEntity, Long> {

    List<FixedScheduleEntity> findByUserIdAndStartTimeBetweenOrderByStartTimeAsc(
            Long userId,
            OffsetDateTime start,
            OffsetDateTime end);
}
