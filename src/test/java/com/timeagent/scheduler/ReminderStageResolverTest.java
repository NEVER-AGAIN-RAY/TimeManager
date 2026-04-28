package com.timeagent.scheduler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.domain.enums.ReminderStage;
import com.timeagent.domain.enums.TaskStatus;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;

class ReminderStageResolverTest {

    private final ReminderProperties properties = new ReminderProperties();
    private final ReminderStageResolver resolver = new ReminderStageResolver(properties);

    @Test
    void shouldResolvePreStartStage() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T09:00:00+08:00");
        TaskEntity task = task(now.plusMinutes(5), now.plusMinutes(35), TaskStatus.PLANNED);

        ReminderStage stage = resolver.resolve(task, now).orElseThrow();

        assertEquals(ReminderStage.PRE_START, stage);
    }

    @Test
    void shouldResolveInProgressStage() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T09:20:00+08:00");
        TaskEntity task = task(now.minusMinutes(20), now.plusMinutes(40), TaskStatus.IN_PROGRESS);

        ReminderStage stage = resolver.resolve(task, now).orElseThrow();

        assertEquals(ReminderStage.IN_PROGRESS, stage);
    }

    @Test
    void shouldResolvePostEndStage() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T10:20:00+08:00");
        TaskEntity task = task(now.minusMinutes(40), now.minusMinutes(1), TaskStatus.COMPLETED);

        ReminderStage stage = resolver.resolve(task, now).orElseThrow();

        assertEquals(ReminderStage.POST_END, stage);
    }

    @Test
    void shouldReturnEmptyForCancelledTask() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T09:00:00+08:00");
        TaskEntity task = task(now.plusMinutes(5), now.plusMinutes(35), TaskStatus.CANCELLED);

        assertTrue(resolver.resolve(task, now).isEmpty());
    }

    private TaskEntity task(OffsetDateTime start, OffsetDateTime end, TaskStatus status) {
        TaskEntity task = new TaskEntity();
        task.setPlannedStartTime(start);
        task.setPlannedEndTime(end);
        task.setStatus(status);
        return task;
    }
}
