package com.timeagent.scheduler;

import com.timeagent.domain.entity.ReminderFailureLogEntity;
import com.timeagent.domain.entity.ReminderOutboxEventEntity;
import com.timeagent.domain.enums.ReminderOutboxStatus;
import com.timeagent.repository.ReminderFailureLogRepository;
import com.timeagent.repository.ReminderOutboxEventRepository;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReminderOutboxStateService {

    private final ReminderOutboxEventRepository reminderOutboxEventRepository;
    private final ReminderFailureLogRepository reminderFailureLogRepository;

    @Transactional
    public List<ReminderOutboxEventEntity> claimDispatchableEvents(OffsetDateTime now, int batchSize) {
        return reminderOutboxEventRepository.claimDispatchableEvents(now, batchSize);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markSent(Long eventId, OffsetDateTime now) {
        reminderOutboxEventRepository.transitionToSent(
                eventId,
                ReminderOutboxStatus.PROCESSING,
                ReminderOutboxStatus.SENT,
                now);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markRetry(Long eventId, int attempt, String errorMessage, OffsetDateTime nextRetryAt) {
        reminderOutboxEventRepository.transitionToRetry(
                eventId,
                ReminderOutboxStatus.PROCESSING,
                ReminderOutboxStatus.RETRY,
                attempt,
                errorMessage,
                nextRetryAt);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markDead(Long eventId, int attempt, String errorMessage) {
        reminderOutboxEventRepository.transitionToDead(
                eventId,
                ReminderOutboxStatus.PROCESSING,
                ReminderOutboxStatus.DEAD,
                attempt,
                errorMessage);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void persistFailure(ReminderOutboxEventEntity event, int attempt, String errorMessage, OffsetDateTime now) {
        ReminderFailureLogEntity failure = new ReminderFailureLogEntity();
        failure.setTaskId(event.getTaskId());
        failure.setStage(event.getStage());
        failure.setAttempt(attempt);
        failure.setErrorMessage(errorMessage);
        failure.setFailedAt(now);
        reminderFailureLogRepository.save(failure);
    }
}
