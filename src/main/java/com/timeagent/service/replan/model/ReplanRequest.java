package com.timeagent.service.replan.model;

import com.timeagent.domain.entity.FixedScheduleEntity;
import com.timeagent.domain.entity.TaskEntity;
import java.time.OffsetDateTime;
import java.util.List;

public record ReplanRequest(
        Long userId,
        OffsetDateTime anchorTime,
        boolean insertImmediately,
        TaskEntity insertedTask,
        List<TaskEntity> remainingTasks,
        List<FixedScheduleEntity> fixedSchedules,
        OffsetDateTime dayEnd,
        int maxBufferedTasks) {
}
