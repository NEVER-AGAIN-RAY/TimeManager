package com.timeagent.agent.observability;

import com.timeagent.agent.governance.AiCallContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class AiDecisionLogger {

    public void logSuccess(AiCallContext context, long latencyMs) {
        log.info(
                "ai_decision_trace requestId={} capability={} provider={} model={} templateKey={} templateVersion={} "
                        + "inputHash={} result=success errorCode=NONE latencyMs={}",
                context.requestId(),
                context.capability(),
                context.provider(),
                context.model(),
                nullToDash(context.templateKey()),
                nullToDash(context.templateVersion()),
                context.inputHash(),
                latencyMs);
    }

    public void logFailure(AiCallContext context, long latencyMs, String errorCode, String summaryMessage) {
        log.warn(
                "ai_decision_trace requestId={} capability={} provider={} model={} templateKey={} templateVersion={} "
                        + "inputHash={} result=failed errorCode={} latencyMs={} message={}",
                context.requestId(),
                context.capability(),
                context.provider(),
                context.model(),
                nullToDash(context.templateKey()),
                nullToDash(context.templateVersion()),
                context.inputHash(),
                errorCode,
                latencyMs,
                summaryMessage);
    }

    private String nullToDash(String value) {
        return value == null ? "-" : value;
    }
}
