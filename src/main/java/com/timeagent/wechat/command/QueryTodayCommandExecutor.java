package com.timeagent.wechat.command;

import com.timeagent.service.ScheduleService;
import com.timeagent.wechat.WechatSchedulePresenter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class QueryTodayCommandExecutor implements CommandExecutor {

    private final ScheduleService scheduleService;
    private final WechatSchedulePresenter presenter;

    @Override
    public CommandType supportType() {
        return CommandType.QUERY_TODAY;
    }

    @Override
    public String execute(CommandExecutionContext context) {
        return presenter.presentDailySchedule(scheduleService.getDailySchedule(context.userId(), context.currentUserDate()));
    }
}
