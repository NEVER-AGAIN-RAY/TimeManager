package com.timeagent.service.replan;

import static org.assertj.core.api.Assertions.assertThat;

import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.domain.enums.TaskPriority;
import com.timeagent.domain.enums.TaskStatus;
import com.timeagent.service.replan.model.ReplanFallbackAction;
import com.timeagent.service.replan.model.ReplanRequest;
import com.timeagent.service.replan.model.ReplanResult;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class GreedyReplanStrategyTest {

    private final GreedyReplanStrategy strategy = new GreedyReplanStrategy(
            new TaskScoringPolicy(),
            new ScheduleConstraintChecker(),
            new ConflictDetector(),
            new FallbackPolicy());

    @Test
    void shouldBufferWhenNotUrgent() {
        TaskEntity inserted = buildTask("插单任务", TaskPriority.MEDIUM, TaskStatus.DEFERRED, "2026-04-27T09:00:00+08:00", 30);
        ReplanRequest request = new ReplanRequest(
                1L,
                inserted.getPlannedStartTime(),
                false,
                inserted,
                List.of(),
                List.of(),
                inserted.getPlannedStartTime().toLocalDate().plusDays(1).atStartOfDay().atOffset(inserted.getPlannedStartTime().getOffset()),
                8);

        ReplanResult result = strategy.replan(request);

        assertThat(result.fallbackAction()).isEqualTo(ReplanFallbackAction.BUFFERED_ONLY);
        assertThat(result.tasks()).hasSize(1);
    }

    @Test
    void shouldReplanByPriorityAndDeadline() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T09:00:00+08:00");
        TaskEntity inserted = buildTask("紧急插单", TaskPriority.HIGH, TaskStatus.PLANNED, "2026-04-27T09:00:00+08:00", 30);
        TaskEntity high = buildTask("高优先任务", TaskPriority.HIGH, TaskStatus.PLANNED, "2026-04-27T11:00:00+08:00", 30);
        high.setDeadline(now.plusHours(2));
        TaskEntity low = buildTask("低优先任务", TaskPriority.LOW, TaskStatus.PLANNED, "2026-04-27T10:00:00+08:00", 30);

        ReplanRequest request = new ReplanRequest(
                1L,
                now,
                true,
                inserted,
                List.of(low, high),
                List.of(),
                now.toLocalDate().plusDays(1).atStartOfDay().atOffset(now.getOffset()),
                8);
        ReplanResult result = strategy.replan(request);

        assertThat(result.fallbackAction()).isEqualTo(ReplanFallbackAction.NONE);
        assertThat(result.tasks()).extracting(TaskEntity::getTitle)
                .containsExactly("紧急插单", "高优先任务", "低优先任务");
    }

    @Test
    void shouldFailWhenBufferCapacityExceededForNonUrgentInterrupt() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T09:00:00+08:00");
        TaskEntity inserted = buildTask("临时插单", TaskPriority.MEDIUM, TaskStatus.DEFERRED, "2026-04-27T09:00:00+08:00", 30);
        TaskEntity bufferedTask = buildTask("缓冲任务", TaskPriority.LOW, TaskStatus.DEFERRED, "2026-04-27T11:00:00+08:00", 30);
        bufferedTask.setBuffered(true);
        ReplanRequest request = new ReplanRequest(
                1L,
                now,
                false,
                inserted,
                List.of(bufferedTask),
                List.of(),
                now.toLocalDate().plusDays(1).atStartOfDay().atOffset(now.getOffset()),
                1);

        ReplanResult result = strategy.replan(request);

        assertThat(result.fallbackAction()).isEqualTo(ReplanFallbackAction.FAILED);
        assertThat(result.conflicts()).isNotEmpty();
    }

    private TaskEntity buildTask(
            String title,
            TaskPriority priority,
            TaskStatus status,
            String start,
            int minutes) {
        TaskEntity task = new TaskEntity();
        task.setTitle(title);
        task.setPriority(priority);
        task.setStatus(status);
        task.setMovable(true);
        task.setPlannedStartTime(OffsetDateTime.parse(start));
        task.setPlannedDurationMinutes(minutes);
        task.setPlannedEndTime(task.getPlannedStartTime().plusMinutes(minutes));
        return task;
    }
}
