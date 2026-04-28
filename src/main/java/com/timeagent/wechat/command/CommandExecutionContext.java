package com.timeagent.wechat.command;

import java.time.LocalDate;

public record CommandExecutionContext(Long userId, ParsedCommand command, LocalDate currentUserDate) {}
