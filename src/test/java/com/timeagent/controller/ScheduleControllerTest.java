package com.timeagent.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.timeagent.controller.mapper.TaskMapper;
import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.domain.enums.TaskPriority;
import com.timeagent.domain.enums.TaskStatus;
import com.timeagent.service.ScheduleService;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.jpa.mapping.JpaMetamodelMappingContext;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ScheduleController.class)
@AutoConfigureMockMvc(addFilters = false)
class ScheduleControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ScheduleService scheduleService;

    @MockBean
    private TaskMapper taskMapper;

    @MockBean
    private JpaMetamodelMappingContext jpaMetamodelMappingContext;

    @Test
    void shouldReturnApiResponseWithTaskDtoList() throws Exception {
        TaskEntity task = new TaskEntity();
        task.setId(1L);
        task.setTitle("写周报");
        task.setPlannedStartTime(OffsetDateTime.parse("2026-04-27T09:00:00+08:00"));
        task.setPlannedEndTime(OffsetDateTime.parse("2026-04-27T09:30:00+08:00"));
        task.setPlannedDurationMinutes(30);
        task.setPriority(TaskPriority.MEDIUM);
        task.setStatus(TaskStatus.PLANNED);
        task.setBuffered(false);

        when(scheduleService.getDailySchedule(1L, java.time.LocalDate.of(2026, 4, 27))).thenReturn(List.of(task));
        when(taskMapper.toDtoList(List.of(task))).thenCallRealMethod();
        when(taskMapper.toDto(task)).thenCallRealMethod();

        mockMvc.perform(get("/api/v1/schedules/1").param("day", "2026-04-27"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(1))
                .andExpect(jsonPath("$.data[0].title").value("写周报"))
                .andExpect(jsonPath("$.error").doesNotExist());
    }

    @Test
    void shouldNotExposeWechatDebugEndpointInDefaultProfile() throws Exception {
        mockMvc.perform(post("/api/v1/schedules/wechat/debug")
                        .param("wechatId", "u001")
                        .param("content", "unknown"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error.code").value("TA-5000"));
    }
}
