package com.timeagent.wechat.command;

public enum CommandType {
    INTERRUPT,
    START_TASK,
    COMPLETE_TASK,
    DEFER_TASK,
    CANCEL_TASK,
    QUERY_BUFFER,
    QUERY_TODAY,
    UNKNOWN
}
