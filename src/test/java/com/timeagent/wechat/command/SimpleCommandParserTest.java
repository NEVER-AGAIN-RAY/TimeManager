package com.timeagent.wechat.command;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SimpleCommandParserTest {

    private final SimpleCommandParser parser = new SimpleCommandParser();

    @Test
    void shouldParseInterruptCommand() {
        ParsedCommand command = parser.parse("插单 写周报");
        assertThat(command.getType()).isEqualTo(CommandType.INTERRUPT);
        assertThat(command.getTaskTitle()).isEqualTo("写周报");
    }

    @Test
    void shouldParseCompleteWithDuration() {
        ParsedCommand command = parser.parse("完成 写周报 35");
        assertThat(command.getType()).isEqualTo(CommandType.COMPLETE_TASK);
        assertThat(command.getTaskTitle()).isEqualTo("写周报");
        assertThat(command.getActualDurationMinutes()).isEqualTo(35);
    }

    @Test
    void shouldParseTodayQuery() {
        ParsedCommand command = parser.parse("今日计划");
        assertThat(command.getType()).isEqualTo(CommandType.QUERY_TODAY);
    }

    @Test
    void shouldParseDeferCommand() {
        ParsedCommand command = parser.parse("推迟 写周报 15");
        assertThat(command.getType()).isEqualTo(CommandType.DEFER_TASK);
        assertThat(command.getTaskTitle()).isEqualTo("写周报");
        assertThat(command.getDeferMinutes()).isEqualTo(15);
    }

    @Test
    void shouldParseCancelCommand() {
        ParsedCommand command = parser.parse("取消 写周报");
        assertThat(command.getType()).isEqualTo(CommandType.CANCEL_TASK);
        assertThat(command.getTaskTitle()).isEqualTo("写周报");
    }

    @Test
    void shouldParseBufferQuery() {
        ParsedCommand command = parser.parse("查看缓冲区");
        assertThat(command.getType()).isEqualTo(CommandType.QUERY_BUFFER);
    }

    @Test
    void shouldParseStartWithoutTitleForSessionFallback() {
        ParsedCommand command = parser.parse("开始");
        assertThat(command.getType()).isEqualTo(CommandType.START_TASK);
        assertThat(command.getTaskTitle()).isNull();
    }

    @Test
    void shouldParseSemanticCompleteCommand() {
        ParsedCommand command = parser.parse("搞定 写周报 40");
        assertThat(command.getType()).isEqualTo(CommandType.COMPLETE_TASK);
        assertThat(command.getTaskTitle()).isEqualTo("写周报");
        assertThat(command.getActualDurationMinutes()).isEqualTo(40);
    }

    @Test
    void shouldParseSemanticContextualDeferCommand() {
        ParsedCommand command = parser.parse("那个任务晚点做");
        assertThat(command.getType()).isEqualTo(CommandType.DEFER_TASK);
        assertThat(command.getTaskTitle()).isEqualTo("那个任务");
        assertThat(command.getDeferMinutes()).isEqualTo(15);
    }

    @Test
    void shouldParseSemanticDailyQuery() {
        ParsedCommand command = parser.parse("今天要做什么");
        assertThat(command.getType()).isEqualTo(CommandType.QUERY_TODAY);
    }
}
