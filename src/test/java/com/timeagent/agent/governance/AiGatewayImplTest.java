package com.timeagent.agent.governance;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.timeagent.agent.observability.AiDecisionLogger;
import com.timeagent.agent.observability.AiObservabilityService;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AiGatewayImplTest {

    private final SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
    private final AiObservabilityService observabilityService = new AiObservabilityService(meterRegistry);
    private final AiDecisionLogger decisionLogger = new AiDecisionLogger();
    private ExecutorService executorService;

    @BeforeEach
    void setUp() {
        executorService = Executors.newFixedThreadPool(2);
    }

    @AfterEach
    void tearDown() {
        executorService.shutdownNow();
        meterRegistry.close();
    }

    @Test
    void shouldRecordSuccessMetricsWhenInvocationSucceeds() {
        AiGatewayImpl gateway = new AiGatewayImpl(defaultProperties(), observabilityService, decisionLogger, executorService);
        AiCallContext context = new AiCallContext("req-1", AiCapability.EMBEDDING, "openai", "model-x", null, null, "hash");

        String result = gateway.execute(context, () -> "ok", () -> "fallback");

        assertEquals("ok", result);
        double count = meterRegistry.get("ai_call_total")
                .tag("result", "success")
                .counter()
                .count();
        assertEquals(1.0d, count);
    }

    @Test
    void shouldFallbackAndRecordTimeoutError() {
        AiGovernanceProperties properties = defaultProperties();
        properties.setTimeout(Duration.ofMillis(5));
        properties.setRetryMaxAttempts(1);
        AiGatewayImpl gateway = new AiGatewayImpl(properties, observabilityService, decisionLogger, executorService);
        AiCallContext context = new AiCallContext("req-2", AiCapability.EMBEDDING, "openai", "model-x", null, null, "hash");

        String result = gateway.execute(context, () -> {
            try {
                Thread.sleep(100);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            return "late";
        }, () -> "fallback");

        assertEquals("fallback", result);
        double count = meterRegistry.get("ai_call_error_total")
                .tag("error_code", "TA-5301")
                .counter()
                .count();
        assertEquals(1.0d, count);
    }

    @Test
    void shouldFallbackWhenRateLimiterRejects() {
        AiGovernanceProperties properties = defaultProperties();
        properties.setRetryMaxAttempts(1);
        properties.setRateLimiterLimitForPeriod(1);
        properties.setRateLimiterLimitRefreshPeriod(Duration.ofHours(1));
        properties.setRateLimiterTimeoutDuration(Duration.ZERO);
        AiGatewayImpl gateway = new AiGatewayImpl(properties, observabilityService, decisionLogger, executorService);
        AiCallContext context = new AiCallContext("req-3", AiCapability.EMBEDDING, "openai", "model-x", null, null, "hash");

        gateway.execute(context, () -> "ok", () -> "fallback");
        String second = gateway.execute(context, () -> "ok2", () -> "fallback");

        assertEquals("fallback", second);
        double count = meterRegistry.get("ai_call_error_total")
                .tag("error_code", "TA-5303")
                .counter()
                .count();
        assertEquals(1.0d, count);
    }

    private AiGovernanceProperties defaultProperties() {
        AiGovernanceProperties properties = new AiGovernanceProperties();
        properties.setEnabled(true);
        properties.setTimeout(Duration.ofSeconds(1));
        properties.setRetryMaxAttempts(1);
        properties.setRetryWaitDuration(Duration.ofMillis(10));
        properties.setRetryExponentialMultiplier(1.0d);
        properties.setCircuitBreakerSlidingWindowSize(5);
        properties.setCircuitBreakerFailureRateThreshold(50.0f);
        properties.setCircuitBreakerWaitOpenState(Duration.ofSeconds(1));
        properties.setRateLimiterLimitForPeriod(10);
        properties.setRateLimiterLimitRefreshPeriod(Duration.ofSeconds(1));
        properties.setRateLimiterTimeoutDuration(Duration.ofMillis(10));
        properties.setEmbeddingCostPer1kCharsUsd(0.1d);
        return properties;
    }
}
