package com.timeagent.scheduler;

import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.domain.enums.ReminderStage;
import com.timeagent.scheduler.ReminderProgressCalculator.ReminderProgress;
import org.springframework.stereotype.Component;

@Component
public class ReminderTemplateProvider {

    public String render(TaskEntity task, ReminderStage stage, ReminderProgress progress) {
        return switch (stage) {
            case PRE_START -> "提醒：任务即将开始 - " + task.getTitle();
            case IN_PROGRESS -> "进度提醒：" + task.getTitle() + "，已进行 "
                    + progress.usedMinutes() + " 分钟，剩余 "
                    + progress.remainingMinutes() + " 分钟（" + progress.percent() + "%）。";
            case POST_END -> "任务结束提醒：" + task.getTitle() + "，请及时确认完成情况。";
        };
    }
}
