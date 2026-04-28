package com.timeagent.agent.governance;

import java.time.Duration;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "time-agent.ai.governance")
public class AiGovernanceProperties {

    private boolean enabled = true;
    private Duration timeout = Duration.ofSeconds(8);
    private int retryMaxAttempts = 2;
    private Duration retryWaitDuration = Duration.ofMillis(300);
    private double retryExponentialMultiplier = 2.0;
    private int circuitBreakerSlidingWindowSize = 20;
    private float circuitBreakerFailureRateThreshold = 50.0f;
    private Duration circuitBreakerWaitOpenState = Duration.ofSeconds(30);
    private int rateLimiterLimitForPeriod = 20;
    private Duration rateLimiterLimitRefreshPeriod = Duration.ofSeconds(1);
    private Duration rateLimiterTimeoutDuration = Duration.ofMillis(200);
    private double embeddingCostPer1kCharsUsd = 0.0001;
}
