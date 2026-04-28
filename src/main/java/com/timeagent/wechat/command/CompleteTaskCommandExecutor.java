package com.timeagent.wechat.command;

import com.timeagent.service.ScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CompleteTaskCommandExecutor implements CommandExecutor {

    private final ScheduleService scheduleService;

    @Override
    public CommandType supportType() {
        return CommandType.COMPLETE_TASK;
    }

    @Override
    public String execute(CommandExecutionContext context) {
        int duration = context.command().getActualDurationMinutes() == null ? 0 : context.command().getActualDurationMinutes();
        var completed = scheduleService.completeTask(
                context.userId(),
                context.command().getTaskTitle(),
                context.command().getActualDurationMinutes());
        String suffix = duration > 0 ? "（实际耗时 " + duration + " 分钟）" : "";
        String explanation = scheduleService.latestLearningExplanation(completed.getId());
        if (explanation == null || explanation.isBlank()) {
            return "任务已完成：" + completed.getTitle() + suffix;
        }
        return "任务已完成：" + completed.getTitle() + suffix + "\n学习建议：" + explanation;
    }
}
