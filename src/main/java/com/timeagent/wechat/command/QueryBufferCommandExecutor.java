package com.timeagent.wechat.command;

import com.timeagent.service.ScheduleService;
import com.timeagent.wechat.WechatSchedulePresenter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class QueryBufferCommandExecutor implements CommandExecutor {

    private final ScheduleService scheduleService;
    private final WechatSchedulePresenter presenter;

    @Override
    public CommandType supportType() {
        return CommandType.QUERY_BUFFER;
    }

    @Override
    public String execute(CommandExecutionContext context) {
        return presenter.presentBufferedTasks(scheduleService.getBufferedTasks(context.userId()));
    }
}
