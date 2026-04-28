package com.timeagent.scheduler;

import com.timeagent.common.time.TimeProvider;
import com.timeagent.domain.entity.ReminderFailureLogEntity;
import com.timeagent.domain.entity.ReminderOutboxEventEntity;
import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.domain.enums.ReminderOutboxStatus;
import com.timeagent.domain.enums.ReminderStage;
import com.timeagent.domain.enums.TaskStatus;
import com.timeagent.repository.ReminderFailureLogRepository;
import com.timeagent.repository.ReminderOutboxEventRepository;
import com.timeagent.repository.TaskRepository;
import com.timeagent.scheduler.ReminderProgressCalculator.ReminderProgress;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReminderScheduler {

    private final TaskRepository taskRepository;
    private final ReminderOutboxEventRepository reminderOutboxEventRepository;
    private final ReminderFailureLogRepository reminderFailureLogRepository;
    private final TimeProvider timeProvider;
    private final ReminderProperties reminderProperties;
    private final ReminderStageResolver reminderStageResolver;
    private final ReminderDedupKeyBuilder reminderDedupKeyBuilder;
    private final ReminderRetryPolicy reminderRetryPolicy;
    private final ReminderProgressCalculator reminderProgressCalculator;
    private final ReminderTemplateProvider reminderTemplateProvider;

    @Scheduled(cron = "0 */5 * * * *")
    @Transactional
    public void triggerReminderScan() {
        OffsetDateTime now = timeProvider.now();
        OffsetDateTime triggerTime = now.plusMinutes(reminderProperties.getScanAheadMinutes());
        List<TaskEntity> candidates = taskRepository.findReminderCandidates(
                List.of(TaskStatus.PLANNED, TaskStatus.IN_PROGRESS),
                triggerTime,
                now);
        for (TaskEntity task : candidates) {
            int currentAttempts = task.getReminderAttemptCount() == null ? 0 : task.getReminderAttemptCount();
            if (reminderRetryPolicy.shouldStop(currentAttempts, reminderProperties)) {
                continue;
            }
            ReminderStage stage = reminderStageResolver.resolve(task, now).orElse(null);
            if (stage == null) {
                continue;
            }
            if (stage == ReminderStage.POST_END && task.getLastReminderStage() == ReminderStage.POST_END) {
                continue;
            }
            String dedupKey = reminderDedupKeyBuilder.build(task, stage, now);
            if (dedupKey.equals(task.getReminderDedupKey())) {
                continue;
            }
            try {
                ReminderProgress progress = reminderProgressCalculator.calculate(task, now);
                String message = reminderTemplateProvider.render(task, stage, progress);
                if (reminderOutboxEventRepository.existsByDedupKey(dedupKey)) {
                    continue;
                }
                ReminderOutboxEventEntity outboxEvent = new ReminderOutboxEventEntity();
                outboxEvent.setTaskId(task.getId());
                outboxEvent.setWechatId(task.getUser().getWechatId());
                outboxEvent.setStage(stage);
                outboxEvent.setDedupKey(dedupKey);
                outboxEvent.setMessageBody(message);
                outboxEvent.setStatus(ReminderOutboxStatus.PENDING);
                outboxEvent.setAttemptCount(0);
                reminderOutboxEventRepository.save(outboxEvent);
                task.setLastReminderStage(stage);
                task.setReminderDedupKey(dedupKey);
                task.setNextReminderAt(now.plusMinutes(reminderProperties.getInTaskIntervalMinutes()));
                task.setReminderAttemptCount(0);
            } catch (RuntimeException ex) {
                int nextAttempt = reminderRetryPolicy.nextAttempt(currentAttempts);
                task.setReminderAttemptCount(nextAttempt);
                task.setNextReminderAt(reminderRetryPolicy.nextRetryAt(nextAttempt, now, reminderProperties));
                persistFailure(task.getId(), stage, nextAttempt, ex, now);
                log.warn("Reminder send failed for taskId={}, attempt={}", task.getId(), nextAttempt, ex);
            }
            taskRepository.save(task);
        }
    }

    private void persistFailure(Long taskId, ReminderStage stage, int attempt, RuntimeException ex, OffsetDateTime now) {
        ReminderFailureLogEntity failure = new ReminderFailureLogEntity();
        failure.setTaskId(taskId);
        failure.setStage(stage);
        failure.setAttempt(attempt);
        failure.setErrorMessage(ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage());
        failure.setFailedAt(now);
        reminderFailureLogRepository.save(failure);
    }
}
