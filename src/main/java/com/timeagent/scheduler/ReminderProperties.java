package com.timeagent.scheduler;

import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "time-agent.reminder")
public class ReminderProperties {

    @Min(1)
    private long preTaskMinutes = 10;

    @Min(1)
    private long inTaskIntervalMinutes = 15;

    @Min(1)
    private int maxRetryAttempts = 3;

    @Min(1)
    private long retryBaseMinutes = 1;

    @Min(1)
    private long scanAheadMinutes = 10;
}
