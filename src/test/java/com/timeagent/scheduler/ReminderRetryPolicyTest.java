package com.timeagent.scheduler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;

class ReminderRetryPolicyTest {

    private final ReminderRetryPolicy policy = new ReminderRetryPolicy();

    @Test
    void shouldUseExponentialBackoff() {
        ReminderProperties properties = new ReminderProperties();
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T09:00:00+08:00");

        assertEquals(now.plusMinutes(1), policy.nextRetryAt(1, now, properties));
        assertEquals(now.plusMinutes(2), policy.nextRetryAt(2, now, properties));
        assertEquals(now.plusMinutes(4), policy.nextRetryAt(3, now, properties));
    }

    @Test
    void shouldStopWhenAttemptsReachedLimit() {
        ReminderProperties properties = new ReminderProperties();
        properties.setMaxRetryAttempts(3);

        assertFalse(policy.shouldStop(2, properties));
        assertTrue(policy.shouldStop(3, properties));
    }
}
