package com.timeagent.wechat.command;

import com.timeagent.service.ScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StartTaskCommandExecutor implements CommandExecutor {

    private final ScheduleService scheduleService;

    @Override
    public CommandType supportType() {
        return CommandType.START_TASK;
    }

    @Override
    public String execute(CommandExecutionContext context) {
        return "任务已开始：" + scheduleService.startTask(context.userId(), context.command().getTaskTitle()).getTitle();
    }
}
