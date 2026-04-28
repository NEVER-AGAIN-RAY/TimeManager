package com.timeagent.service.replan;

import com.timeagent.domain.entity.FixedScheduleEntity;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ScheduleConstraintChecker {

    public OffsetDateTime nextAvailableStart(
            OffsetDateTime preferredStart,
            int durationMinutes,
            List<FixedScheduleEntity> fixedSchedules) {
        OffsetDateTime cursor = preferredStart;
        boolean adjusted;
        do {
            adjusted = false;
            OffsetDateTime proposedEnd = cursor.plusMinutes(durationMinutes);
            for (FixedScheduleEntity fixed : fixedSchedules) {
                if (overlaps(cursor, proposedEnd, fixed.getStartTime(), fixed.getEndTime())) {
                    cursor = fixed.getEndTime();
                    adjusted = true;
                    break;
                }
            }
        } while (adjusted);
        return cursor;
    }

    public boolean overlapsAnyFixed(
            OffsetDateTime start,
            OffsetDateTime end,
            List<FixedScheduleEntity> fixedSchedules) {
        for (FixedScheduleEntity fixed : fixedSchedules) {
            if (overlaps(start, end, fixed.getStartTime(), fixed.getEndTime())) {
                return true;
            }
        }
        return false;
    }

    private boolean overlaps(OffsetDateTime aStart, OffsetDateTime aEnd, OffsetDateTime bStart, OffsetDateTime bEnd) {
        return aStart.isBefore(bEnd) && bStart.isBefore(aEnd);
    }
}
