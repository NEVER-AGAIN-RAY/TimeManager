package com.timeagent.service.impl;

import com.timeagent.agent.DecisionAgent;
import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.domain.enums.TaskPriority;
import com.timeagent.domain.enums.TaskStatus;
import com.timeagent.repository.TaskRepository;
import com.timeagent.service.ScheduleService;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ScheduleServiceImpl implements ScheduleService {

    private final TaskRepository taskRepository;
    private final DecisionAgent decisionAgent;

    @Override
    public List<TaskEntity> getDailySchedule(Long userId, LocalDate day) {
        OffsetDateTime dayStart = day.atStartOfDay().atZone(ZoneId.of("Asia/Shanghai")).toOffsetDateTime();
        OffsetDateTime dayEnd = day.plusDays(1).atStartOfDay().atZone(ZoneId.of("Asia/Shanghai")).toOffsetDateTime();
        return taskRepository.findByUserIdAndPlannedStartTimeBetweenOrderByPlannedStartTimeAsc(userId, dayStart, dayEnd);
    }

    @Override
    public List<TaskEntity> replanAfterInterrupt(Long userId, String interruptRequest) {
        boolean insertNow = decisionAgent.shouldInsertImmediately(interruptRequest);
        List<TaskEntity> replanned = new ArrayList<>();
        if (!insertNow) {
            return replanned;
        }

        TaskEntity interruptTask = new TaskEntity();
        interruptTask.setTitle(interruptRequest);
        interruptTask.setPriority(TaskPriority.HIGH);
        interruptTask.setStatus(TaskStatus.PLANNED);
        interruptTask.setBuffered(false);
        interruptTask.setPlannedDurationMinutes(30);
        interruptTask.setPlannedStartTime(OffsetDateTime.now());
        interruptTask.setPlannedEndTime(OffsetDateTime.now().plusMinutes(30));
        replanned.add(interruptTask);
        return replanned;
    }
}
