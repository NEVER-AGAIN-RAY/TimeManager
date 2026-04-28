package com.timeagent.wechat.command;

import com.timeagent.service.ScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DeferTaskCommandExecutor implements CommandExecutor {

    private final ScheduleService scheduleService;

    @Override
    public CommandType supportType() {
        return CommandType.DEFER_TASK;
    }

    @Override
    public String execute(CommandExecutionContext context) {
        int minutes = context.command().getDeferMinutes() == null ? 0 : context.command().getDeferMinutes();
        return "任务已推迟：" + scheduleService.deferTask(context.userId(), context.command().getTaskTitle(), minutes).getTitle()
                + "（+" + minutes + "分钟）";
    }
}
