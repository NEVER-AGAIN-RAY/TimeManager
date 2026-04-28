package com.timeagent.service.replan;

import com.timeagent.domain.entity.FixedScheduleEntity;
import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.service.replan.model.ConflictDetail;
import com.timeagent.service.replan.model.ConflictType;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ConflictDetector {

    public List<ConflictDetail> detect(
            List<TaskEntity> replannedTasks,
            List<FixedScheduleEntity> fixedSchedules,
            LocalDate anchorDay) {
        List<ConflictDetail> conflicts = new ArrayList<>();
        for (TaskEntity task : replannedTasks) {
            for (FixedScheduleEntity fixed : fixedSchedules) {
                if (task.getPlannedStartTime().isBefore(fixed.getEndTime())
                        && fixed.getStartTime().isBefore(task.getPlannedEndTime())) {
                    conflicts.add(new ConflictDetail(
                            ConflictType.OVERLAP_FIXED_EVENT,
                            task.getId(),
                            fixed.getTitle(),
                            "任务与固定日程冲突"));
                }
            }
            if (!task.getPlannedEndTime().toLocalDate().equals(anchorDay)) {
                conflicts.add(new ConflictDetail(
                        ConflictType.NO_AVAILABLE_SLOT_TODAY,
                        task.getId(),
                        task.getTitle(),
                        "当天剩余时间不足"));
            }
            if (task.getDeadline() != null && task.getPlannedEndTime().isAfter(task.getDeadline())) {
                conflicts.add(new ConflictDetail(
                        ConflictType.DEADLINE_EXCEEDED,
                        task.getId(),
                        task.getTitle(),
                        "计划结束时间 " + task.getPlannedEndTime() + " 超过截止时间 " + task.getDeadline()));
            }
        }
        return conflicts;
    }

    public ConflictDetail immovableBlocking(TaskEntity task, OffsetDateTime cursor) {
        return new ConflictDetail(
                ConflictType.IMMOVABLE_TASK_BLOCKING,
                task.getId(),
                task.getTitle(),
                "不可移动任务阻塞当前排程点: " + cursor);
    }

    public ConflictDetail fixedEventShiftApplied(TaskEntity task, OffsetDateTime originalStart, OffsetDateTime shiftedStart) {
        return new ConflictDetail(
                ConflictType.FIXED_EVENT_SHIFT_APPLIED,
                task.getId(),
                task.getTitle(),
                "起始时间从 " + originalStart + " 顺延到 " + shiftedStart);
    }

    public ConflictDetail bufferCapacityExceeded(TaskEntity task, int currentBuffered, int maxBuffered) {
        return new ConflictDetail(
                ConflictType.BUFFER_CAPACITY_EXCEEDED,
                task == null ? null : task.getId(),
                task == null ? "BUFFER" : task.getTitle(),
                "当前缓冲任务数=" + currentBuffered + "，上限=" + maxBuffered);
    }
}
