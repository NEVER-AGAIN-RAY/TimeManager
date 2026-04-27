package com.timeagent.agent.impl;

import com.timeagent.agent.DecisionAgent;
import org.springframework.stereotype.Component;

@Component
public class DeepSeekDecisionAgent implements DecisionAgent {

    @Override
    public boolean shouldInsertImmediately(String interruptRequest) {
        String lower = interruptRequest == null ? "" : interruptRequest.toLowerCase();
        return lower.contains("紧急") || lower.contains("马上") || lower.contains("urgent");
    }
}
