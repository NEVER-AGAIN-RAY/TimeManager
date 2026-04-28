package com.timeagent.service;

import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.service.replan.model.ReplanResult;
import java.time.LocalDate;
import java.util.List;

public interface ScheduleService {

    List<TaskEntity> getDailySchedule(Long userId, LocalDate day);

    ReplanResult replanAfterInterrupt(Long userId, String interruptRequest);

    TaskEntity startTask(Long userId, String taskTitle);

    TaskEntity completeTask(Long userId, String taskTitle, Integer actualDurationMinutes);

    String latestLearningExplanation(Long taskId);

    TaskEntity deferTask(Long userId, String taskTitle, Integer deferMinutes);

    TaskEntity cancelTask(Long userId, String taskTitle);

    List<TaskEntity> getBufferedTasks(Long userId);

    List<TaskEntity> findActiveTaskCandidates(Long userId, String taskTitleHint, int limit);
}
