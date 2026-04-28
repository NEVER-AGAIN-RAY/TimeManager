package com.timeagent.service.replan;

import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.domain.enums.TaskStatus;
import com.timeagent.service.replan.model.ConflictDetail;
import com.timeagent.service.replan.model.ReplanFallbackAction;
import com.timeagent.service.replan.model.ReplanRequest;
import com.timeagent.service.replan.model.ReplanResult;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GreedyReplanStrategy implements ReplanStrategy {

    private final TaskScoringPolicy taskScoringPolicy;
    private final ScheduleConstraintChecker scheduleConstraintChecker;
    private final ConflictDetector conflictDetector;
    private final FallbackPolicy fallbackPolicy;

    @Override
    public ReplanResult replan(ReplanRequest request) {
        if (!request.insertImmediately()) {
            int bufferedCount = countBufferedTasks(request.remainingTasks());
            if (bufferedCount >= request.maxBufferedTasks()) {
                List<ConflictDetail> conflicts = List.of(conflictDetector.bufferCapacityExceeded(
                        request.insertedTask(),
                        bufferedCount,
                        request.maxBufferedTasks()));
                return new ReplanResult(
                        false,
                        ReplanFallbackAction.FAILED,
                        List.of(request.insertedTask()),
                        conflicts,
                        "缓冲区已满，无法继续接收非紧急插单。");
            }
            TaskEntity buffered = request.insertedTask();
            buffered.setBuffered(true);
            return new ReplanResult(
                    false,
                    ReplanFallbackAction.BUFFERED_ONLY,
                    List.of(buffered),
                    List.of(),
                    "非紧急插单，已加入缓冲区。");
        }

        List<ConflictDetail> conflicts = new ArrayList<>();
        List<TaskEntity> replanned = doReplan(request, false, conflicts);
        boolean hasConflict = !conflicts.isEmpty();
        ReplanFallbackAction fallbackAction = fallbackPolicy.decide(true, hasConflict);

        if (fallbackAction == ReplanFallbackAction.MOVE_MOVABLE_ONLY) {
            List<ConflictDetail> secondConflicts = new ArrayList<>();
            List<TaskEntity> movableOnly = doReplan(request, true, secondConflicts);
            if (secondConflicts.isEmpty()) {
                return new ReplanResult(
                        true,
                        ReplanFallbackAction.MOVE_MOVABLE_ONLY,
                        movableOnly,
                        List.of(),
                        "重排发生冲突，已回退为仅移动可移动任务。");
            }
            return new ReplanResult(
                    false,
                    ReplanFallbackAction.FAILED,
                    List.of(request.insertedTask()),
                    secondConflicts,
                    "紧急插单重排失败，建议进入缓冲区。");
        }

        return new ReplanResult(
                true,
                ReplanFallbackAction.NONE,
                replanned,
                List.of(),
                "紧急插单已完成并重排后续任务。");
    }

    private List<TaskEntity> doReplan(
            ReplanRequest request,
            boolean movableOnly,
            List<ConflictDetail> conflicts) {
        List<TaskEntity> candidates = new ArrayList<>(request.remainingTasks());
        candidates.removeIf(task -> task.getStatus() == TaskStatus.COMPLETED || task.getStatus() == TaskStatus.CANCELLED);
        candidates.sort(Comparator
                .comparingInt((TaskEntity task) -> taskScoringPolicy.score(task, request.anchorTime())).reversed()
                .thenComparing(TaskEntity::getPlannedStartTime));

        OffsetDateTime cursor = request.insertedTask().getPlannedEndTime();
        List<TaskEntity> replanned = new ArrayList<>();
        replanned.add(request.insertedTask());

        for (TaskEntity task : candidates) {
            boolean taskMovable = !Boolean.FALSE.equals(task.getMovable());
            if (!taskMovable && movableOnly) {
                continue;
            }
            if (!taskMovable) {
                if (task.getPlannedStartTime().isBefore(cursor)) {
                    conflicts.add(conflictDetector.immovableBlocking(task, cursor));
                    continue;
                }
                cursor = task.getPlannedEndTime();
                replanned.add(task);
                continue;
            }

            int minutes = task.getPlannedDurationMinutes() == null ? 30 : task.getPlannedDurationMinutes();
            OffsetDateTime originalStart = cursor;
            OffsetDateTime start = scheduleConstraintChecker.nextAvailableStart(cursor, minutes, request.fixedSchedules());
            if (start.isAfter(originalStart)) {
                conflicts.add(conflictDetector.fixedEventShiftApplied(task, originalStart, start));
            }
            OffsetDateTime end = start.plusMinutes(minutes);
            if (request.dayEnd() != null && end.isAfter(request.dayEnd())) {
                conflicts.add(new ConflictDetail(
                        com.timeagent.service.replan.model.ConflictType.NO_AVAILABLE_SLOT_TODAY,
                        task.getId(),
                        task.getTitle(),
                        "排期结束时间 " + end + " 超过当天上限 " + request.dayEnd()));
                continue;
            }
            task.setPlannedStartTime(start);
            task.setPlannedEndTime(end);
            cursor = end;
            replanned.add(task);
        }

        List<ConflictDetail> detected = conflictDetector.detect(
                replanned,
                request.fixedSchedules(),
                request.anchorTime().toLocalDate());
        conflicts.addAll(detected);
        replanned.sort(Comparator.comparing(TaskEntity::getPlannedStartTime));
        return replanned;
    }

    private int countBufferedTasks(List<TaskEntity> tasks) {
        return (int) tasks.stream()
                .filter(task -> Boolean.TRUE.equals(task.getBuffered()))
                .filter(task -> task.getStatus() == TaskStatus.DEFERRED || task.getStatus() == TaskStatus.PLANNED)
                .count();
    }
}
