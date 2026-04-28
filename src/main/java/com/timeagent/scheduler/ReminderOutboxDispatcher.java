package com.timeagent.scheduler;

import com.timeagent.common.time.TimeProvider;
import com.timeagent.common.observability.BusinessMetricsService;
import com.timeagent.domain.entity.ReminderOutboxEventEntity;
import com.timeagent.wechat.WeChatGateway;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReminderOutboxDispatcher {

    private final ReminderOutboxStateService reminderOutboxStateService;
    private final WeChatGateway weChatGateway;
    private final ReminderProperties reminderProperties;
    private final ReminderRetryPolicy reminderRetryPolicy;
    private final TimeProvider timeProvider;
    private final BusinessMetricsService businessMetricsService;

    @Scheduled(cron = "0 */1 * * * *")
    public void dispatch() {
        OffsetDateTime now = timeProvider.now();
        List<ReminderOutboxEventEntity> events = reminderOutboxStateService.claimDispatchableEvents(now, 100);
        for (ReminderOutboxEventEntity event : events) {
            sendOrRetry(event, now);
        }
    }

    private void sendOrRetry(ReminderOutboxEventEntity event, OffsetDateTime now) {
        long startedAt = System.nanoTime();
        try {
            weChatGateway.sendMessage(event.getWechatId(), event.getMessageBody());
            reminderOutboxStateService.markSent(event.getId(), now);
            businessMetricsService.recordReminderDispatch("sent", event.getStage() == null ? null : event.getStage().name());
            return;
        } catch (RuntimeException ex) {
            int currentAttempts = event.getAttemptCount() == null ? 0 : event.getAttemptCount();
            int nextAttempt = reminderRetryPolicy.nextAttempt(currentAttempts);
            String errorMessage = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
            if (reminderRetryPolicy.shouldStop(nextAttempt, reminderProperties)) {
                reminderOutboxStateService.markDead(event.getId(), nextAttempt, errorMessage);
                businessMetricsService.recordReminderDispatch("dead", event.getStage() == null ? null : event.getStage().name());
            } else {
                reminderOutboxStateService.markRetry(
                        event.getId(),
                        nextAttempt,
                        errorMessage,
                        reminderRetryPolicy.nextRetryAt(nextAttempt, now, reminderProperties));
                businessMetricsService.recordReminderDispatch("retry", event.getStage() == null ? null : event.getStage().name());
            }
            reminderOutboxStateService.persistFailure(event, nextAttempt, errorMessage, now);
            log.warn("Reminder outbox dispatch failed, eventId={}, attempt={}", event.getId(), nextAttempt, ex);
        } finally {
            businessMetricsService.recordReminderDispatchLatency(
                    event.getStage() == null ? null : event.getStage().name(),
                    java.time.Duration.ofNanos(System.nanoTime() - startedAt));
        }
    }
}
