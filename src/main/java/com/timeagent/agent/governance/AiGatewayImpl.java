package com.timeagent.agent.governance;

import com.timeagent.agent.observability.AiDecisionLogger;
import com.timeagent.agent.observability.AiObservabilityService;
import com.timeagent.common.exception.BizException;
import com.timeagent.common.exception.ErrorCode;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.core.IntervalFunction;
import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterConfig;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.timelimiter.TimeLimiter;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

@Slf4j
@Component
public class AiGatewayImpl implements AiGateway {

    private final AiGovernanceProperties properties;
    private final AiObservabilityService observabilityService;
    private final AiDecisionLogger decisionLogger;
    private final ExecutorService aiCallExecutor;
    private final CircuitBreaker circuitBreaker;
    private final Retry retry;
    private final RateLimiter rateLimiter;
    private final TimeLimiter timeLimiter;

    public AiGatewayImpl(
            AiGovernanceProperties properties,
            AiObservabilityService observabilityService,
            AiDecisionLogger decisionLogger,
            ExecutorService aiCallExecutor) {
        this.properties = properties;
        this.observabilityService = observabilityService;
        this.decisionLogger = decisionLogger;
        this.aiCallExecutor = aiCallExecutor;
        this.circuitBreaker = CircuitBreaker.of("aiGateway", CircuitBreakerConfig.custom()
                .slidingWindowSize(properties.getCircuitBreakerSlidingWindowSize())
                .failureRateThreshold(properties.getCircuitBreakerFailureRateThreshold())
                .waitDurationInOpenState(properties.getCircuitBreakerWaitOpenState())
                .build());
        this.retry = Retry.of("aiGateway", RetryConfig.custom()
                .maxAttempts(properties.getRetryMaxAttempts())
                .intervalFunction(IntervalFunction.ofExponentialBackoff(
                        properties.getRetryWaitDuration().toMillis(),
                        properties.getRetryExponentialMultiplier()))
                .retryExceptions(RestClientException.class, RuntimeException.class)
                .build());
        this.rateLimiter = RateLimiter.of("aiGateway", RateLimiterConfig.custom()
                .limitForPeriod(properties.getRateLimiterLimitForPeriod())
                .limitRefreshPeriod(properties.getRateLimiterLimitRefreshPeriod())
                .timeoutDuration(properties.getRateLimiterTimeoutDuration())
                .build());
        this.timeLimiter = TimeLimiter.of(TimeLimiterConfig.custom()
                .timeoutDuration(properties.getTimeout())
                .cancelRunningFuture(true)
                .build());
    }

    @Override
    public <T> T execute(AiCallContext context, Supplier<T> invocation, Supplier<T> fallback) {
        long startNs = System.nanoTime();
        try {
            T result = properties.isEnabled()
                    ? executeWithResilience(invocation)
                    : invocation.get();
            long latencyMs = elapsedMs(startNs);
            double estimatedCostUsd = estimateCostUsd(context);
            observabilityService.recordSuccess(context, latencyMs, estimatedCostUsd);
            decisionLogger.logSuccess(context, latencyMs);
            return result;
        } catch (Exception ex) {
            long latencyMs = elapsedMs(startNs);
            ErrorCode mapped = mapErrorCode(ex);
            observabilityService.recordFailure(context, latencyMs, mapped.getCode());
            decisionLogger.logFailure(context, latencyMs, mapped.getCode(), ex.getMessage());
            log.warn("ai_gateway_degraded requestId={} code={} message={}", context.requestId(), mapped.getCode(), ex.getMessage());
            return fallback.get();
        }
    }

    private <T> T executeWithResilience(Supplier<T> invocation) throws Exception {
        Callable<T> decorated = invocation::get;
        decorated = CircuitBreaker.decorateCallable(circuitBreaker, decorated);
        decorated = RateLimiter.decorateCallable(rateLimiter, decorated);
        decorated = Retry.decorateCallable(retry, decorated);
        final Callable<T> finalDecorated = decorated;
        Callable<T> timed = TimeLimiter.decorateFutureSupplier(timeLimiter, () -> {
            Future<T> future = aiCallExecutor.submit(finalDecorated);
            return future;
        });
        return timed.call();
    }

    private ErrorCode mapErrorCode(Exception ex) {
        if (ex instanceof TimeoutException) {
            return ErrorCode.AI_CALL_TIMEOUT;
        }
        if (CircuitBreaker.State.OPEN.equals(circuitBreaker.getState())) {
            return ErrorCode.AI_CALL_CIRCUIT_OPEN;
        }
        if (ex instanceof io.github.resilience4j.ratelimiter.RequestNotPermitted) {
            return ErrorCode.AI_CALL_RATE_LIMITED;
        }
        if (ex instanceof BizException biz) {
            return biz.getErrorCode();
        }
        return ErrorCode.AI_CALL_UPSTREAM_FAILED;
    }

    private long elapsedMs(long startNs) {
        return (System.nanoTime() - startNs) / 1_000_000;
    }

    private double estimateCostUsd(AiCallContext context) {
        if (context.capability() != AiCapability.EMBEDDING) {
            return 0.0d;
        }
        return properties.getEmbeddingCostPer1kCharsUsd();
    }
}
