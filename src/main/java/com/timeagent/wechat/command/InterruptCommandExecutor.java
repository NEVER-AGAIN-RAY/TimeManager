package com.timeagent.wechat.command;

import com.timeagent.service.ScheduleService;
import com.timeagent.service.replan.model.ReplanResult;
import com.timeagent.wechat.ReplanMessageTemplate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class InterruptCommandExecutor implements CommandExecutor {

    private final ScheduleService scheduleService;
    private final ReplanMessageTemplate replanMessageTemplate;

    @Override
    public CommandType supportType() {
        return CommandType.INTERRUPT;
    }

    @Override
    public String execute(CommandExecutionContext context) {
        ReplanResult result = scheduleService.replanAfterInterrupt(context.userId(), context.command().getTaskTitle());
        return replanMessageTemplate.renderInterruptReply(context.command().getTaskTitle(), result);
    }
}
