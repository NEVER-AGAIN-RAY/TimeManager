package com.timeagent.controller;

import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.service.ScheduleService;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/schedules")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService scheduleService;

    @GetMapping("/{userId}")
    public List<TaskEntity> getDailySchedule(
            @PathVariable Long userId,
            @RequestParam LocalDate day) {
        return scheduleService.getDailySchedule(userId, day);
    }
}
