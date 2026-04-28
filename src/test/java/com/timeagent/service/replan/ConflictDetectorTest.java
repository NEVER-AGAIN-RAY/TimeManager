package com.timeagent.service.replan;

import static org.assertj.core.api.Assertions.assertThat;

import com.timeagent.domain.entity.FixedScheduleEntity;
import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.service.replan.model.ConflictType;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class ConflictDetectorTest {

    private final ConflictDetector detector = new ConflictDetector();

    @Test
    void shouldDetectOverlapWithFixedSchedule() {
        TaskEntity task = new TaskEntity();
        task.setId(1L);
        task.setTitle("写周报");
        task.setPlannedStartTime(OffsetDateTime.parse("2026-04-27T09:10:00+08:00"));
        task.setPlannedEndTime(OffsetDateTime.parse("2026-04-27T09:40:00+08:00"));

        FixedScheduleEntity fixed = new FixedScheduleEntity();
        fixed.setTitle("晨会");
        fixed.setStartTime(OffsetDateTime.parse("2026-04-27T09:00:00+08:00"));
        fixed.setEndTime(OffsetDateTime.parse("2026-04-27T09:30:00+08:00"));

        assertThat(detector.detect(List.of(task), List.of(fixed), LocalDate.of(2026, 4, 27)))
                .anyMatch(conflict -> conflict.type() == ConflictType.OVERLAP_FIXED_EVENT);
    }

    @Test
    void shouldDetectDeadlineExceeded() {
        TaskEntity task = new TaskEntity();
        task.setId(2L);
        task.setTitle("提交材料");
        task.setPlannedStartTime(OffsetDateTime.parse("2026-04-27T10:00:00+08:00"));
        task.setPlannedEndTime(OffsetDateTime.parse("2026-04-27T11:30:00+08:00"));
        task.setDeadline(OffsetDateTime.parse("2026-04-27T11:00:00+08:00"));

        assertThat(detector.detect(List.of(task), List.of(), LocalDate.of(2026, 4, 27)))
                .anyMatch(conflict -> conflict.type() == ConflictType.DEADLINE_EXCEEDED);
    }
}
