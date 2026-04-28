package com.timeagent.scheduler;

import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.domain.enums.ReminderStage;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Component;

@Component
public class ReminderDedupKeyBuilder {

    public String build(TaskEntity task, ReminderStage stage, OffsetDateTime now) {
        if (stage == ReminderStage.POST_END) {
            return task.getId() + ":" + stage.name();
        }
        OffsetDateTime slot = now.truncatedTo(ChronoUnit.MINUTES);
        return task.getId() + ":" + stage.name() + ":" + slot;
    }
}
