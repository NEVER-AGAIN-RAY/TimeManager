package com.timeagent.service.replan;

import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.domain.enums.TaskPriority;
import java.time.Duration;
import java.time.OffsetDateTime;
import org.springframework.stereotype.Component;

@Component
public class TaskScoringPolicy {

    public int score(TaskEntity task, OffsetDateTime anchor) {
        int priorityScore = priorityWeight(task.getPriority());
        int deadlineScore = deadlineWeight(task, anchor);
        return priorityScore + deadlineScore;
    }

    private int priorityWeight(TaskPriority priority) {
        if (priority == null) {
            return 0;
        }
        return switch (priority) {
            case CRITICAL -> 40;
            case HIGH -> 30;
            case MEDIUM -> 20;
            case LOW -> 10;
        };
    }

    private int deadlineWeight(TaskEntity task, OffsetDateTime anchor) {
        if (task.getDeadline() == null) {
            return 0;
        }
        long hours = Math.max(0, Duration.between(anchor, task.getDeadline()).toHours());
        if (hours <= 2) {
            return 30;
        }
        if (hours <= 8) {
            return 20;
        }
        if (hours <= 24) {
            return 10;
        }
        return 0;
    }
}
