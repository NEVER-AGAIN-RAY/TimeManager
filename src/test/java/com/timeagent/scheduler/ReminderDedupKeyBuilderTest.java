package com.timeagent.scheduler;

import static org.assertj.core.api.Assertions.assertThat;

import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.domain.enums.ReminderStage;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;

class ReminderDedupKeyBuilderTest {

    private final ReminderDedupKeyBuilder builder = new ReminderDedupKeyBuilder();

    @Test
    void shouldUseSingleStableKeyForPostEndStage() {
        TaskEntity task = new TaskEntity();
        task.setId(42L);
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T09:10:33+08:00");

        String key = builder.build(task, ReminderStage.POST_END, now);

        assertThat(key).isEqualTo("42:POST_END");
    }
}
