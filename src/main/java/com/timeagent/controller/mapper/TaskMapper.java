package com.timeagent.controller.mapper;

import com.timeagent.controller.dto.TaskDTO;
import com.timeagent.domain.entity.TaskEntity;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class TaskMapper {

    public TaskDTO toDto(TaskEntity entity) {
        return new TaskDTO(
                entity.getId(),
                entity.getTitle(),
                entity.getPlannedStartTime(),
                entity.getPlannedEndTime(),
                entity.getPlannedDurationMinutes(),
                entity.getActualDurationMinutes(),
                entity.getPriority(),
                entity.getStatus(),
                entity.getBuffered());
    }

    public List<TaskDTO> toDtoList(List<TaskEntity> entities) {
        return entities.stream().map(this::toDto).toList();
    }
}
