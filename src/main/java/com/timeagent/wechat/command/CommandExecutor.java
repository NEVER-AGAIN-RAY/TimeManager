package com.timeagent.wechat.command;

public interface CommandExecutor {

    CommandType supportType();

    String execute(CommandExecutionContext context);
}
