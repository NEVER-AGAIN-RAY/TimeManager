package com.timeagent.scheduler;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.scheduler.ReminderProgressCalculator.ReminderProgress;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;

class ReminderProgressCalculatorTest {

    private final ReminderProgressCalculator calculator = new ReminderProgressCalculator();

    @Test
    void shouldCalculateProgressForInProgressTask() {
        TaskEntity task = new TaskEntity();
        task.setPlannedStartTime(OffsetDateTime.parse("2026-04-27T09:00:00+08:00"));
        task.setPlannedEndTime(OffsetDateTime.parse("2026-04-27T10:00:00+08:00"));
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T09:30:00+08:00");

        ReminderProgress progress = calculator.calculate(task, now);

        assertEquals(30, progress.usedMinutes());
        assertEquals(30, progress.remainingMinutes());
        assertEquals(50, progress.percent());
    }

    @Test
    void shouldClampPercentToHundred() {
        TaskEntity task = new TaskEntity();
        task.setPlannedStartTime(OffsetDateTime.parse("2026-04-27T09:00:00+08:00"));
        task.setPlannedEndTime(OffsetDateTime.parse("2026-04-27T10:00:00+08:00"));
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T10:30:00+08:00");

        ReminderProgress progress = calculator.calculate(task, now);

        assertEquals(100, progress.percent());
        assertEquals(0, progress.remainingMinutes());
    }
}
