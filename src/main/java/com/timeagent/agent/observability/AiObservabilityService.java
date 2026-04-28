package com.timeagent.agent.observability;

import com.timeagent.agent.governance.AiCallContext;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AiObservabilityService {

    private final MeterRegistry meterRegistry;

    public void recordSuccess(AiCallContext context, long latencyMs, double estimatedCostUsd) {
        Counter.builder("ai_call_total")
                .tag("provider", context.provider())
                .tag("model", context.model())
                .tag("capability", context.capability().name())
                .tag("result", "success")
                .register(meterRegistry)
                .increment();
        Timer.builder("ai_call_latency_ms")
                .tag("provider", context.provider())
                .tag("model", context.model())
                .tag("capability", context.capability().name())
                .register(meterRegistry)
                .record(latencyMs, TimeUnit.MILLISECONDS);
        DistributionSummary.builder("ai_call_cost_estimated")
                .baseUnit("usd")
                .tag("provider", context.provider())
                .tag("model", context.model())
                .tag("capability", context.capability().name())
                .register(meterRegistry)
                .record(estimatedCostUsd);
    }

    public void recordFailure(AiCallContext context, long latencyMs, String errorCode) {
        Counter.builder("ai_call_total")
                .tag("provider", context.provider())
                .tag("model", context.model())
                .tag("capability", context.capability().name())
                .tag("result", "failed")
                .register(meterRegistry)
                .increment();
        Counter.builder("ai_call_error_total")
                .tag("provider", context.provider())
                .tag("model", context.model())
                .tag("capability", context.capability().name())
                .tag("error_code", errorCode)
                .register(meterRegistry)
                .increment();
        Timer.builder("ai_call_latency_ms")
                .tag("provider", context.provider())
                .tag("model", context.model())
                .tag("capability", context.capability().name())
                .register(meterRegistry)
                .record(latencyMs, TimeUnit.MILLISECONDS);
    }
}
