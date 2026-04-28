package com.timeagent.scheduler;

import com.timeagent.domain.entity.TaskEntity;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Component;

@Component
public class ReminderProgressCalculator {

    public ReminderProgress calculate(TaskEntity task, OffsetDateTime now) {
        long usedMinutes = Math.max(0, ChronoUnit.MINUTES.between(task.getPlannedStartTime(), now));
        long totalMinutes = Math.max(1, ChronoUnit.MINUTES.between(task.getPlannedStartTime(), task.getPlannedEndTime()));
        long remainingMinutes = Math.max(0, ChronoUnit.MINUTES.between(now, task.getPlannedEndTime()));
        int percent = (int) Math.min(100, Math.round((usedMinutes * 100.0) / totalMinutes));
        return new ReminderProgress(usedMinutes, remainingMinutes, percent);
    }

    public record ReminderProgress(long usedMinutes, long remainingMinutes, int percent) {}
}
