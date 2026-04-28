package com.timeagent.scheduler;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.timeagent.common.time.TimeProvider;
import com.timeagent.domain.entity.ReminderFailureLogEntity;
import com.timeagent.domain.entity.ReminderOutboxEventEntity;
import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.domain.entity.UserProfileEntity;
import com.timeagent.domain.enums.ReminderStage;
import com.timeagent.domain.enums.TaskStatus;
import com.timeagent.repository.ReminderFailureLogRepository;
import com.timeagent.repository.ReminderOutboxEventRepository;
import com.timeagent.repository.TaskRepository;
import com.timeagent.scheduler.ReminderProgressCalculator.ReminderProgress;
import com.timeagent.wechat.WeChatGateway;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReminderSchedulerTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private ReminderFailureLogRepository reminderFailureLogRepository;

    @Mock
    private ReminderOutboxEventRepository reminderOutboxEventRepository;

    @Mock
    private TimeProvider timeProvider;

    @Mock
    private ReminderProperties reminderProperties;

    @Mock
    private ReminderStageResolver reminderStageResolver;

    @Mock
    private ReminderDedupKeyBuilder reminderDedupKeyBuilder;

    @Mock
    private ReminderRetryPolicy reminderRetryPolicy;

    @Mock
    private ReminderProgressCalculator reminderProgressCalculator;

    @Mock
    private ReminderTemplateProvider reminderTemplateProvider;

    @InjectMocks
    private ReminderScheduler reminderScheduler;

    @Test
    void shouldSendReminderAndPersistTaskState() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T09:00:00+08:00");
        TaskEntity task = buildTask(now.plusMinutes(5), now.plusMinutes(35), TaskStatus.PLANNED);
        when(timeProvider.now()).thenReturn(now);
        String dedupKey = task.getId() + ":PRE_START:" + now;
        when(reminderProperties.getScanAheadMinutes()).thenReturn(10L);
        when(reminderProperties.getInTaskIntervalMinutes()).thenReturn(15L);
        when(taskRepository.findReminderCandidates(any(), any(), any())).thenReturn(List.of(task));
        when(reminderRetryPolicy.shouldStop(0, reminderProperties)).thenReturn(false);
        when(reminderStageResolver.resolve(task, now)).thenReturn(java.util.Optional.of(ReminderStage.PRE_START));
        when(reminderDedupKeyBuilder.build(task, ReminderStage.PRE_START, now)).thenReturn(dedupKey);
        when(reminderOutboxEventRepository.existsByDedupKey(dedupKey)).thenReturn(false);
        when(reminderProgressCalculator.calculate(task, now)).thenReturn(new ReminderProgress(0, 30, 0));
        when(reminderTemplateProvider.render(eq(task), eq(ReminderStage.PRE_START), any()))
                .thenReturn("提醒：任务即将开始 - 写周报");

        reminderScheduler.triggerReminderScan();

        verify(reminderOutboxEventRepository).save(any(ReminderOutboxEventEntity.class));
        verify(taskRepository).save(task);
    }

    @Test
    void shouldSkipWhenReminderAlreadyDeduplicated() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T09:00:00+08:00");
        TaskEntity task = buildTask(now.plusMinutes(5), now.plusMinutes(35), TaskStatus.PLANNED);
        String dedupKey = task.getId() + ":PRE_START:" + now;
        task.setReminderDedupKey(dedupKey);
        when(timeProvider.now()).thenReturn(now);
        when(reminderProperties.getScanAheadMinutes()).thenReturn(10L);
        when(taskRepository.findReminderCandidates(any(), any(), any())).thenReturn(List.of(task));
        when(reminderRetryPolicy.shouldStop(0, reminderProperties)).thenReturn(false);
        when(reminderStageResolver.resolve(task, now)).thenReturn(java.util.Optional.of(ReminderStage.PRE_START));
        when(reminderDedupKeyBuilder.build(task, ReminderStage.PRE_START, now)).thenReturn(dedupKey);

        reminderScheduler.triggerReminderScan();

        verify(reminderOutboxEventRepository, never()).save(any());
    }

    @Test
    void shouldPersistFailureAndBackoffWhenSendFails() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T09:00:00+08:00");
        TaskEntity task = buildTask(now.plusMinutes(5), now.plusMinutes(35), TaskStatus.PLANNED);
        when(timeProvider.now()).thenReturn(now);
        when(reminderProperties.getScanAheadMinutes()).thenReturn(10L);
        when(taskRepository.findReminderCandidates(any(), any(), any())).thenReturn(List.of(task));
        when(reminderRetryPolicy.shouldStop(0, reminderProperties)).thenReturn(false);
        when(reminderRetryPolicy.nextAttempt(0)).thenReturn(1);
        when(reminderRetryPolicy.nextRetryAt(1, now, reminderProperties)).thenReturn(now.plusMinutes(1));
        when(reminderStageResolver.resolve(task, now)).thenReturn(java.util.Optional.of(ReminderStage.PRE_START));
        String dedupKey = task.getId() + ":PRE_START:" + now;
        when(reminderDedupKeyBuilder.build(task, ReminderStage.PRE_START, now)).thenReturn(dedupKey);
        when(reminderOutboxEventRepository.existsByDedupKey(dedupKey)).thenThrow(new RuntimeException("db down"));
        when(reminderProgressCalculator.calculate(task, now)).thenReturn(new ReminderProgress(0, 30, 0));
        when(reminderTemplateProvider.render(eq(task), eq(ReminderStage.PRE_START), any()))
                .thenReturn("提醒：任务即将开始 - 写周报");

        reminderScheduler.triggerReminderScan();

        verify(reminderFailureLogRepository).save(any(ReminderFailureLogEntity.class));
        verify(taskRepository).save(task);
    }

    @Test
    void shouldSkipPostEndWhenAlreadySentOnce() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T09:00:00+08:00");
        TaskEntity task = buildTask(now.minusMinutes(40), now.minusMinutes(10), TaskStatus.IN_PROGRESS);
        task.setLastReminderStage(ReminderStage.POST_END);
        when(timeProvider.now()).thenReturn(now);
        when(reminderProperties.getScanAheadMinutes()).thenReturn(10L);
        when(taskRepository.findReminderCandidates(any(), any(), any())).thenReturn(List.of(task));
        when(reminderRetryPolicy.shouldStop(0, reminderProperties)).thenReturn(false);
        when(reminderStageResolver.resolve(task, now)).thenReturn(java.util.Optional.of(ReminderStage.POST_END));

        reminderScheduler.triggerReminderScan();

        verify(reminderOutboxEventRepository, never()).save(any());
        verify(taskRepository, never()).save(any());
    }

    private TaskEntity buildTask(OffsetDateTime start, OffsetDateTime end, TaskStatus status) {
        UserProfileEntity user = new UserProfileEntity();
        user.setWechatId("wx_001");
        TaskEntity task = new TaskEntity();
        task.setId(1L);
        task.setTitle("写周报");
        task.setStatus(status);
        task.setUser(user);
        task.setPlannedStartTime(start);
        task.setPlannedEndTime(end);
        task.setReminderAttemptCount(0);
        return task;
    }
}
