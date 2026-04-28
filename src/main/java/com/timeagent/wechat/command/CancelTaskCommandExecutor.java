package com.timeagent.wechat.command;

import com.timeagent.service.ScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CancelTaskCommandExecutor implements CommandExecutor {

    private final ScheduleService scheduleService;

    @Override
    public CommandType supportType() {
        return CommandType.CANCEL_TASK;
    }

    @Override
    public String execute(CommandExecutionContext context) {
        return "任务已取消：" + scheduleService.cancelTask(context.userId(), context.command().getTaskTitle()).getTitle();
    }
}
