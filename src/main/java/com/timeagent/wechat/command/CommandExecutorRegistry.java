package com.timeagent.wechat.command;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class CommandExecutorRegistry {

    private final Map<CommandType, CommandExecutor> registry = new EnumMap<>(CommandType.class);

    public CommandExecutorRegistry(List<CommandExecutor> executors) {
        for (CommandExecutor executor : executors) {
            registry.put(executor.supportType(), executor);
        }
    }

    public CommandExecutor get(CommandType type) {
        return registry.get(type);
    }
}
