package com.timeagent.scheduler;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.domain.enums.ReminderStage;
import com.timeagent.scheduler.ReminderProgressCalculator.ReminderProgress;
import org.junit.jupiter.api.Test;

class ReminderTemplateProviderTest {

    private final ReminderTemplateProvider provider = new ReminderTemplateProvider();

    @Test
    void shouldRenderInProgressTemplateWithPercent() {
        TaskEntity task = new TaskEntity();
        task.setTitle("写周报");

        String message = provider.render(task, ReminderStage.IN_PROGRESS, new ReminderProgress(20, 10, 67));

        assertTrue(message.contains("67%"));
        assertTrue(message.contains("已进行 20 分钟"));
    }
}
