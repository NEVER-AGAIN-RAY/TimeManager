package com.timeagent.common.observability;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BusinessMetricsService {

    private final MeterRegistry meterRegistry;

    public void recordCommand(String commandType, String result) {
        Counter.builder("time_agent_command_total")
                .tag("command_type", normalize(commandType))
                .tag("result", normalize(result))
                .register(meterRegistry)
                .increment();
    }

    public void recordReminderDispatch(String result, String stage) {
        Counter.builder("time_agent_reminder_dispatch_total")
                .tag("result", normalize(result))
                .tag("stage", normalize(stage))
                .register(meterRegistry)
                .increment();
    }

    public void recordReminderDispatchLatency(String stage, Duration duration) {
        Timer.builder("time_agent_reminder_dispatch_latency")
                .tag("stage", normalize(stage))
                .register(meterRegistry)
                .record(duration);
    }

    public void recordCommandLatency(String commandType, Duration duration) {
        Timer.builder("time_agent_command_latency")
                .tag("command_type", normalize(commandType))
                .register(meterRegistry)
                .record(duration);
    }

    public void recordReplan(String result, String fallbackAction) {
        Counter.builder("time_agent_replan_total")
                .tag("result", normalize(result))
                .tag("fallback_action", normalize(fallbackAction))
                .register(meterRegistry)
                .increment();
    }

    public void recordErrorCode(String errorCode, String httpStatus) {
        Counter.builder("time_agent_error_code_total")
                .tag("error_code", normalize(errorCode))
                .tag("http_status", normalize(httpStatus))
                .register(meterRegistry)
                .increment();
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return "unknown";
        }
        return value;
    }
}
