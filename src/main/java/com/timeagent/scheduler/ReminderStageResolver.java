package com.timeagent.scheduler;

import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.domain.enums.ReminderStage;
import com.timeagent.domain.enums.TaskStatus;
import java.time.OffsetDateTime;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReminderStageResolver {

    private final ReminderProperties reminderProperties;

    public Optional<ReminderStage> resolve(TaskEntity task, OffsetDateTime now) {
        if (task.getStatus() == TaskStatus.PLANNED
                && !now.isBefore(task.getPlannedStartTime().minusMinutes(reminderProperties.getPreTaskMinutes()))
                && now.isBefore(task.getPlannedStartTime())) {
            return Optional.of(ReminderStage.PRE_START);
        }
        if (task.getStatus() == TaskStatus.IN_PROGRESS && now.isBefore(task.getPlannedEndTime())) {
            return Optional.of(ReminderStage.IN_PROGRESS);
        }
        if ((task.getStatus() == TaskStatus.IN_PROGRESS || task.getStatus() == TaskStatus.COMPLETED)
                && !now.isBefore(task.getPlannedEndTime())) {
            return Optional.of(ReminderStage.POST_END);
        }
        return Optional.empty();
    }
}
