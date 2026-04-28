package com.timeagent.wechat.command;

public interface CommandParser {

    ParsedCommand parse(String rawText);
}
