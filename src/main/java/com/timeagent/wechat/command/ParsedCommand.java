package com.timeagent.wechat.command;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class ParsedCommand {
    CommandType type;
    String taskTitle;
    Integer actualDurationMinutes;
    Integer deferMinutes;
    String rawText;
}
