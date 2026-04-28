package com.timeagent.wechat;

import com.timeagent.wechat.command.ParsedCommand;

public record DialogueOrchestrationResult(ParsedCommand commandToExecute, String immediateReply) {

    public static DialogueOrchestrationResult execute(ParsedCommand command) {
        return new DialogueOrchestrationResult(command, null);
    }

    public static DialogueOrchestrationResult immediate(String reply) {
        return new DialogueOrchestrationResult(null, reply);
    }
}
