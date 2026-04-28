package com.timeagent.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.timeagent.agent.DecisionAgent;
import com.timeagent.common.exception.BizException;
import com.timeagent.common.exception.ErrorCode;
import com.timeagent.common.observability.BusinessMetricsService;
import com.timeagent.common.time.TimeProvider;
import com.timeagent.common.time.UserTimeZoneResolver;
import com.timeagent.domain.entity.FixedScheduleEntity;
import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.domain.entity.UserProfileEntity;
import com.timeagent.domain.enums.TaskStatus;
import com.timeagent.repository.FixedScheduleRepository;
import com.timeagent.repository.TaskRepository;
import com.timeagent.repository.UserProfileRepository;
import com.timeagent.service.impl.ScheduleServiceImpl;
import com.timeagent.service.learning.LearningFeedbackService;
import com.timeagent.service.replan.ReplanStrategy;
import com.timeagent.service.replan.model.ReplanFallbackAction;
import com.timeagent.service.replan.model.ReplanRequest;
import com.timeagent.service.replan.model.ReplanResult;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ScheduleServiceImplTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private DecisionAgent decisionAgent;

    @Mock
    private UserProfileRepository userProfileRepository;

    @Mock
    private FixedScheduleRepository fixedScheduleRepository;

    @Mock
    private ReplanStrategy replanStrategy;

    @Mock
    private TimeProvider timeProvider;

    @Mock
    private UserTimeZoneResolver userTimeZoneResolver;

    @Mock
    private LearningFeedbackService learningFeedbackService;

    @Mock
    private BusinessMetricsService businessMetricsService;

    @InjectMocks
    private ScheduleServiceImpl scheduleService;

    @Test
    void shouldInsertInterruptTaskWhenAgentMarksUrgent() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T09:00:00+08:00");
        UserProfileEntity user = new UserProfileEntity();
        user.setId(1L);
        when(userProfileRepository.findById(1L)).thenReturn(Optional.of(user));
        when(timeProvider.now()).thenReturn(now);
        when(decisionAgent.shouldInsertImmediately("我现在要马上处理报税")).thenReturn(true);
        when(taskRepository.findByUserIdAndStatusInOrderByPlannedStartTimeAsc(any(), anyList())).thenReturn(List.of());
        when(fixedScheduleRepository.findByUserIdAndStartTimeBetweenOrderByStartTimeAsc(any(), any(), any()))
                .thenReturn(List.of());
        TaskEntity urgent = new TaskEntity();
        urgent.setBuffered(false);
        urgent.setPlannedStartTime(now);
        ReplanResult result = new ReplanResult(
                true,
                ReplanFallbackAction.NONE,
                List.of(urgent),
                List.of(),
                "ok");
        when(replanStrategy.replan(any(ReplanRequest.class))).thenReturn(result);
        when(taskRepository.saveAll(anyList())).thenReturn(List.of(urgent));

        ReplanResult actual = scheduleService.replanAfterInterrupt(1L, "我现在要马上处理报税");
        assertThat(actual.tasks()).hasSize(1).allMatch(task -> Boolean.FALSE.equals(task.getBuffered()));
    }

    @Test
    void shouldBufferInterruptTaskWhenAgentMarksNotUrgent() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T09:00:00+08:00");
        UserProfileEntity user = new UserProfileEntity();
        user.setId(1L);
        when(userProfileRepository.findById(1L)).thenReturn(Optional.of(user));
        when(timeProvider.now()).thenReturn(now);
        when(decisionAgent.shouldInsertImmediately("我想刷一会短视频")).thenReturn(false);
        when(taskRepository.findByUserIdAndStatusInOrderByPlannedStartTimeAsc(any(), anyList())).thenReturn(List.of());
        when(fixedScheduleRepository.findByUserIdAndStartTimeBetweenOrderByStartTimeAsc(any(), any(), any()))
                .thenReturn(List.of());
        TaskEntity buffered = new TaskEntity();
        buffered.setBuffered(true);
        ReplanResult result = new ReplanResult(
                false,
                ReplanFallbackAction.BUFFERED_ONLY,
                List.of(buffered),
                List.of(),
                "buffered");
        when(replanStrategy.replan(any(ReplanRequest.class))).thenReturn(result);
        when(taskRepository.saveAll(anyList())).thenReturn(List.of(buffered));

        ReplanResult actual = scheduleService.replanAfterInterrupt(1L, "我想刷一会短视频");
        assertThat(actual.tasks()).hasSize(1).allMatch(task -> Boolean.TRUE.equals(task.getBuffered()));
    }

    @Test
    void shouldUseUserTimeZoneWhenQueryDailySchedule() {
        OffsetDateTime start = OffsetDateTime.parse("2026-04-27T00:00:00+09:00");
        OffsetDateTime end = OffsetDateTime.parse("2026-04-28T00:00:00+09:00");
        when(userTimeZoneResolver.resolveForUser(1L)).thenReturn(ZoneId.of("Asia/Tokyo"));
        when(taskRepository.findByUserIdAndPlannedStartTimeBetweenOrderByPlannedStartTimeAsc(1L, start, end))
                .thenReturn(List.of());

        List<TaskEntity> tasks = scheduleService.getDailySchedule(1L, LocalDate.of(2026, 4, 27));
        assertThat(tasks).isEmpty();
    }

    @Test
    void shouldThrowBizExceptionWhenCompleteInvalidStatus() {
        TaskEntity task = new TaskEntity();
        task.setStatus(TaskStatus.CANCELLED);
        when(taskRepository.findTopByUserIdAndTitleContainingIgnoreCaseAndStatusInOrderByPlannedStartTimeAsc(
                1L, "写周报", List.of(TaskStatus.PLANNED, TaskStatus.IN_PROGRESS, TaskStatus.DEFERRED)))
                .thenReturn(Optional.of(task));

        assertThatThrownBy(() -> scheduleService.completeTask(1L, "写周报", 30))
                .isInstanceOf(BizException.class)
                .extracting(ex -> ((BizException) ex).getErrorCode())
                .isEqualTo(ErrorCode.TASK_STATUS_INVALID);
    }

    @Test
    void shouldTriggerLearningAfterCompleteTask() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T09:00:00+08:00");
        UserProfileEntity user = new UserProfileEntity();
        user.setId(1L);
        TaskEntity task = new TaskEntity();
        task.setId(10L);
        task.setUser(user);
        task.setTitle("写周报");
        task.setStatus(TaskStatus.IN_PROGRESS);
        task.setPlannedDurationMinutes(30);
        when(taskRepository.findTopByUserIdAndTitleContainingIgnoreCaseAndStatusInOrderByPlannedStartTimeAsc(
                1L, "写周报", List.of(TaskStatus.PLANNED, TaskStatus.IN_PROGRESS, TaskStatus.DEFERRED)))
                .thenReturn(Optional.of(task));
        when(taskRepository.saveAndFlush(any(TaskEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TaskEntity completed = scheduleService.completeTask(1L, "写周报", 35);

        assertThat(completed.getStatus()).isEqualTo(TaskStatus.COMPLETED);
        verify(learningFeedbackService).onTaskCompleted(user, completed);
    }

    @Test
    void shouldNotFailCompleteWhenLearningFails() {
        UserProfileEntity user = new UserProfileEntity();
        user.setId(1L);
        TaskEntity task = new TaskEntity();
        task.setId(11L);
        task.setUser(user);
        task.setTitle("写周报");
        task.setStatus(TaskStatus.IN_PROGRESS);
        when(taskRepository.findTopByUserIdAndTitleContainingIgnoreCaseAndStatusInOrderByPlannedStartTimeAsc(
                1L, "写周报", List.of(TaskStatus.PLANNED, TaskStatus.IN_PROGRESS, TaskStatus.DEFERRED)))
                .thenReturn(Optional.of(task));
        when(taskRepository.saveAndFlush(any(TaskEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        doThrow(new RuntimeException("learning down")).when(learningFeedbackService).onTaskCompleted(any(), any());

        TaskEntity completed = scheduleService.completeTask(1L, "写周报", 35);

        assertThat(completed.getStatus()).isEqualTo(TaskStatus.COMPLETED);
    }

    @Test
    void shouldDeferTask() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T09:00:00+08:00");
        TaskEntity task = new TaskEntity();
        task.setTitle("写周报");
        task.setStatus(TaskStatus.PLANNED);
        task.setPlannedStartTime(now.plusMinutes(10));
        task.setPlannedEndTime(now.plusMinutes(40));
        when(taskRepository.findTopByUserIdAndTitleContainingIgnoreCaseAndStatusInOrderByPlannedStartTimeAsc(
                1L, "写周报", List.of(TaskStatus.PLANNED, TaskStatus.IN_PROGRESS, TaskStatus.DEFERRED)))
                .thenReturn(Optional.of(task));
        when(taskRepository.saveAndFlush(any(TaskEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TaskEntity actual = scheduleService.deferTask(1L, "写周报", 15);

        assertThat(actual.getStatus()).isEqualTo(TaskStatus.DEFERRED);
        assertThat(actual.getBuffered()).isTrue();
        assertThat(actual.getPlannedStartTime()).isEqualTo(now.plusMinutes(25));
    }

    @Test
    void shouldCancelTask() {
        TaskEntity task = new TaskEntity();
        task.setTitle("写周报");
        task.setStatus(TaskStatus.IN_PROGRESS);
        when(taskRepository.findTopByUserIdAndTitleContainingIgnoreCaseAndStatusInOrderByPlannedStartTimeAsc(
                1L, "写周报", List.of(TaskStatus.PLANNED, TaskStatus.IN_PROGRESS, TaskStatus.DEFERRED)))
                .thenReturn(Optional.of(task));
        when(taskRepository.saveAndFlush(any(TaskEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TaskEntity actual = scheduleService.cancelTask(1L, "写周报");

        assertThat(actual.getStatus()).isEqualTo(TaskStatus.CANCELLED);
    }

    @Test
    void shouldQueryBufferedTasks() {
        TaskEntity deferredTask = new TaskEntity();
        deferredTask.setTitle("缓冲任务");
        deferredTask.setStatus(TaskStatus.DEFERRED);
        deferredTask.setPlannedStartTime(OffsetDateTime.parse("2026-04-27T10:00:00+08:00"));
        when(taskRepository.findByUserIdAndBufferedTrueAndStatusInOrderByPlannedStartTimeAsc(
                eq(1L),
                anyList())).thenReturn(List.of(deferredTask));

        List<TaskEntity> tasks = scheduleService.getBufferedTasks(1L);

        assertThat(tasks).extracting(TaskEntity::getTitle).contains("缓冲任务");
    }
}
