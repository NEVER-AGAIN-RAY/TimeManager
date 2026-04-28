package com.timeagent.controller.dto;

import com.timeagent.domain.enums.TaskPriority;
import com.timeagent.domain.enums.TaskStatus;
import java.time.OffsetDateTime;

public record TaskDTO(
        Long id,
        String title,
        OffsetDateTime plannedStartTime,
        OffsetDateTime plannedEndTime,
        Integer plannedDurationMinutes,
        Integer actualDurationMinutes,
        TaskPriority priority,
        TaskStatus status,
        Boolean buffered) {
}
