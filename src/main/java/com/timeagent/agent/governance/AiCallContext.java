package com.timeagent.agent.governance;

public record AiCallContext(
        String requestId,
        AiCapability capability,
        String provider,
        String model,
        String templateKey,
        String templateVersion,
        String inputHash) {
}
