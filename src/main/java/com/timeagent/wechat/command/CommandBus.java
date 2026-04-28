package com.timeagent.wechat.command;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CommandBus {

    private final CommandExecutorRegistry registry;

    public String dispatch(CommandExecutionContext context) {
        CommandExecutor executor = registry.get(context.command().getType());
        if (executor == null) {
            throw new IllegalStateException("No executor for command type: " + context.command().getType());
        }
        return executor.execute(context);
    }
}
