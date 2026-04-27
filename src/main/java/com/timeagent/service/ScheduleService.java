package com.timeagent.service;

import com.timeagent.domain.entity.TaskEntity;
import java.time.LocalDate;
import java.util.List;

public interface ScheduleService {

    List<TaskEntity> getDailySchedule(Long userId, LocalDate day);

    List<TaskEntity> replanAfterInterrupt(Long userId, String interruptRequest);
}
