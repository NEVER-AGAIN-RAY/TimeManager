package com.timeagent.wechat.command;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CommandBusTest {

    @Mock
    private CommandExecutorRegistry registry;

    @Mock
    private CommandExecutor executor;

    @InjectMocks
    private CommandBus commandBus;

    @Test
    void shouldDispatchToMatchedExecutor() {
        ParsedCommand command = ParsedCommand.builder().type(CommandType.QUERY_TODAY).build();
        CommandExecutionContext context = new CommandExecutionContext(1L, command, LocalDate.of(2026, 4, 27));
        when(registry.get(CommandType.QUERY_TODAY)).thenReturn(executor);
        when(executor.execute(context)).thenReturn("今日计划");

        String reply = commandBus.dispatch(context);

        assertThat(reply).isEqualTo("今日计划");
    }
}
