package com.timeagent.service.impl;

import com.timeagent.agent.DecisionAgent;
import com.timeagent.common.exception.BizException;
import com.timeagent.common.exception.ErrorCode;
import com.timeagent.common.observability.BusinessMetricsService;
import com.timeagent.common.time.TimeProvider;
import com.timeagent.common.time.UserTimeZoneResolver;
import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.domain.entity.UserProfileEntity;
import com.timeagent.domain.enums.TaskPriority;
import com.timeagent.domain.enums.TaskStatus;
import com.timeagent.repository.FixedScheduleRepository;
import com.timeagent.repository.MemoryFeedbackRepository;
import com.timeagent.repository.TaskRepository;
import com.timeagent.repository.UserProfileRepository;
import com.timeagent.service.ScheduleService;
import com.timeagent.service.learning.LearningFeedbackService;
import com.timeagent.service.replan.ReplanStrategy;
import com.timeagent.service.replan.model.ReplanFallbackAction;
import com.timeagent.service.replan.model.ReplanRequest;
import com.timeagent.service.replan.model.ReplanResult;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ScheduleServiceImpl implements ScheduleService {

    private final TaskRepository taskRepository;
    private final UserProfileRepository userProfileRepository;
    private final FixedScheduleRepository fixedScheduleRepository;
    private final MemoryFeedbackRepository memoryFeedbackRepository;
    private final DecisionAgent decisionAgent;
    private final ReplanStrategy replanStrategy;
    private final LearningFeedbackService learningFeedbackService;
    private final TimeProvider timeProvider;
    private final UserTimeZoneResolver userTimeZoneResolver;
    private final BusinessMetricsService businessMetricsService;

    @Override
    @Transactional(readOnly = true)
    public List<TaskEntity> getDailySchedule(Long userId, LocalDate day) {
        ZoneId userZone = userTimeZoneResolver.resolveForUser(userId);
        OffsetDateTime dayStart = day.atStartOfDay().atZone(userZone).toOffsetDateTime();
        OffsetDateTime dayEnd = day.plusDays(1).atStartOfDay().atZone(userZone).toOffsetDateTime();
        return taskRepository.findByUserIdAndPlannedStartTimeBetweenOrderByPlannedStartTimeAsc(userId, dayStart, dayEnd);
    }

    @Override
    @Transactional
    public ReplanResult replanAfterInterrupt(Long userId, String interruptRequest) {
        boolean insertNow = decisionAgent.shouldInsertImmediately(interruptRequest);
        TaskEntity interruptTask = buildInterruptTask(
                userId,
                interruptRequest,
                insertNow ? TaskPriority.HIGH : TaskPriority.MEDIUM,
                !insertNow,
                insertNow ? TaskStatus.PLANNED : TaskStatus.DEFERRED);
        List<TaskEntity> activeTasks = taskRepository.findByUserIdAndStatusInOrderByPlannedStartTimeAsc(
                userId,
                List.of(TaskStatus.PLANNED, TaskStatus.IN_PROGRESS, TaskStatus.DEFERRED));
        OffsetDateTime now = timeProvider.now();
        ReplanRequest request = new ReplanRequest(
                userId,
                now,
                insertNow,
                interruptTask,
                activeTasks,
                fixedScheduleRepository.findByUserIdAndStartTimeBetweenOrderByStartTimeAsc(
                        userId,
                        now.toLocalDate().atStartOfDay().atOffset(now.getOffset()),
                        now.toLocalDate().plusDays(1).atStartOfDay().atOffset(now.getOffset())),
                now.toLocalDate().plusDays(1).atStartOfDay().atOffset(now.getOffset()),
                8);
        ReplanResult result = replanStrategy.replan(request);
        if (result.fallbackAction() == ReplanFallbackAction.FAILED) {
            businessMetricsService.recordReplan("failed", result.fallbackAction().name());
            throw new BizException(ErrorCode.REPLAN_FAILED, result.summary());
        }
        businessMetricsService.recordReplan("success", result.fallbackAction().name());
        List<TaskEntity> persisted = new ArrayList<>(taskRepository.saveAll(result.tasks()));
        persisted.sort(Comparator.comparing(TaskEntity::getPlannedStartTime));
        return new ReplanResult(
                result.insertedImmediately(),
                result.fallbackAction(),
                persisted,
                result.conflicts(),
                result.summary());
    }

    @Override
    @Transactional
    public TaskEntity startTask(Long userId, String taskTitle) {
        TaskEntity task = findActiveTaskByTitle(userId, taskTitle);
        if (task.getStatus() != TaskStatus.PLANNED && task.getStatus() != TaskStatus.DEFERRED) {
            throw new BizException(ErrorCode.TASK_STATUS_INVALID, "任务状态不允许开始");
        }
        task.setStatus(TaskStatus.IN_PROGRESS);
        task.setBuffered(false);
        return saveWithOptimisticLockGuard(task);
    }

    @Override
    @Transactional
    public TaskEntity completeTask(Long userId, String taskTitle, Integer actualDurationMinutes) {
        TaskEntity task = findActiveTaskByTitle(userId, taskTitle);
        if (task.getStatus() != TaskStatus.IN_PROGRESS && task.getStatus() != TaskStatus.PLANNED) {
            throw new BizException(ErrorCode.TASK_STATUS_INVALID, "任务状态不允许完成");
        }
        task.setStatus(TaskStatus.COMPLETED);
        if (actualDurationMinutes != null && actualDurationMinutes > 0) {
            task.setActualDurationMinutes(actualDurationMinutes);
        }
        TaskEntity saved = saveWithOptimisticLockGuard(task);
        try {
            learningFeedbackService.onTaskCompleted(saved.getUser(), saved);
        } catch (RuntimeException ex) {
            // Learning loop is best-effort and must not block task completion.
            log.warn("Learning feedback failed for taskId={}", saved.getId(), ex);
        }
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public String latestLearningExplanation(Long taskId) {
        if (taskId == null) {
            return null;
        }
        return memoryFeedbackRepository.findTopByTaskIdOrderByCreatedAtDesc(taskId)
                .map(feedback -> feedback.getNote())
                .orElse(null);
    }

    @Override
    @Transactional
    public TaskEntity deferTask(Long userId, String taskTitle, Integer deferMinutes) {
        TaskEntity task = findActiveTaskByTitle(userId, taskTitle);
        if (deferMinutes == null || deferMinutes <= 0) {
            throw new BizException(ErrorCode.INVALID_COMMAND, "推迟命令需要正整数分钟数，例如：推迟 写周报 15");
        }
        if (task.getStatus() == TaskStatus.COMPLETED || task.getStatus() == TaskStatus.CANCELLED) {
            throw new BizException(ErrorCode.TASK_STATUS_INVALID, "任务状态不允许推迟");
        }
        task.setStatus(TaskStatus.DEFERRED);
        task.setBuffered(true);
        task.setPlannedStartTime(task.getPlannedStartTime().plusMinutes(deferMinutes));
        task.setPlannedEndTime(task.getPlannedEndTime().plusMinutes(deferMinutes));
        return saveWithOptimisticLockGuard(task);
    }

    @Override
    @Transactional
    public TaskEntity cancelTask(Long userId, String taskTitle) {
        TaskEntity task = findActiveTaskByTitle(userId, taskTitle);
        if (task.getStatus() == TaskStatus.COMPLETED || task.getStatus() == TaskStatus.CANCELLED) {
            throw new BizException(ErrorCode.TASK_STATUS_INVALID, "任务状态不允许取消");
        }
        task.setStatus(TaskStatus.CANCELLED);
        task.setBuffered(false);
        return saveWithOptimisticLockGuard(task);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskEntity> getBufferedTasks(Long userId) {
        return taskRepository.findByUserIdAndBufferedTrueAndStatusInOrderByPlannedStartTimeAsc(
                userId,
                List.of(TaskStatus.DEFERRED, TaskStatus.PLANNED));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskEntity> findActiveTaskCandidates(Long userId, String taskTitleHint, int limit) {
        String normalized = taskTitleHint == null ? "" : taskTitleHint.trim();
        if (normalized.isBlank()) {
            return List.of();
        }
        List<TaskEntity> candidates = taskRepository.findByUserIdAndTitleContainingIgnoreCaseAndStatusInOrderByPlannedStartTimeAsc(
                userId,
                normalized,
                List.of(TaskStatus.PLANNED, TaskStatus.IN_PROGRESS, TaskStatus.DEFERRED));
        if (candidates.size() <= limit) {
            return candidates;
        }
        return candidates.subList(0, limit);
    }

    private TaskEntity findActiveTaskByTitle(Long userId, String taskTitle) {
        Optional<TaskEntity> task = taskRepository.findTopByUserIdAndTitleContainingIgnoreCaseAndStatusInOrderByPlannedStartTimeAsc(
                userId,
                taskTitle,
                List.of(TaskStatus.PLANNED, TaskStatus.IN_PROGRESS, TaskStatus.DEFERRED));
        return task.orElseThrow(() -> new BizException(ErrorCode.TASK_NOT_FOUND));
    }

    private TaskEntity buildInterruptTask(
            Long userId,
            String interruptRequest,
            TaskPriority priority,
            boolean buffered,
            TaskStatus status) {
        UserProfileEntity user = userProfileRepository.findById(userId)
                .orElseThrow(() -> new BizException(ErrorCode.USER_NOT_FOUND));
        OffsetDateTime now = timeProvider.now();
        TaskEntity interruptTask = new TaskEntity();
        interruptTask.setUser(user);
        interruptTask.setTitle(interruptRequest);
        interruptTask.setPriority(priority);
        interruptTask.setStatus(status);
        interruptTask.setBuffered(buffered);
        interruptTask.setMovable(true);
        interruptTask.setPlannedDurationMinutes(30);
        interruptTask.setPlannedStartTime(now);
        interruptTask.setPlannedEndTime(now.plusMinutes(30));
        interruptTask.setReminderAttemptCount(0);
        return interruptTask;
    }

    private TaskEntity saveWithOptimisticLockGuard(TaskEntity task) {
        try {
            return taskRepository.saveAndFlush(task);
        } catch (ObjectOptimisticLockingFailureException ex) {
            throw new BizException(ErrorCode.TASK_STATUS_INVALID, "任务刚被其他请求修改，请重试");
        }
    }
}
