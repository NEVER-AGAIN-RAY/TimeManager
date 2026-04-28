package com.timeagent.service.replan.model;

import com.timeagent.domain.entity.TaskEntity;
import java.util.List;

public record ReplanResult(
        boolean insertedImmediately,
        ReplanFallbackAction fallbackAction,
        List<TaskEntity> tasks,
        List<ConflictDetail> conflicts,
        String summary) {

    public int impactedTaskCount() {
        return Math.max(0, tasks.size() - 1);
    }
}
