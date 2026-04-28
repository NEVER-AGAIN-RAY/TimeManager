package com.timeagent.scheduler;

import java.time.OffsetDateTime;
import org.springframework.stereotype.Component;

@Component
public class ReminderRetryPolicy {

    public boolean shouldStop(int attempts, ReminderProperties properties) {
        return attempts >= properties.getMaxRetryAttempts();
    }

    public int nextAttempt(int attempts) {
        return attempts + 1;
    }

    public OffsetDateTime nextRetryAt(int nextAttempt, OffsetDateTime now, ReminderProperties properties) {
        long backoff = (long) (properties.getRetryBaseMinutes() * Math.pow(2, Math.max(0, nextAttempt - 1)));
        return now.plusMinutes(backoff);
    }
}
