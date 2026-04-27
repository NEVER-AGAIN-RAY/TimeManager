package com.timeagent.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.timeagent.agent.DecisionAgent;
import com.timeagent.repository.TaskRepository;
import com.timeagent.service.impl.ScheduleServiceImpl;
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

    @InjectMocks
    private ScheduleServiceImpl scheduleService;

    @Test
    void shouldInsertInterruptTaskWhenAgentMarksUrgent() {
        when(decisionAgent.shouldInsertImmediately("我现在要马上处理报税")).thenReturn(true);

        assertThat(scheduleService.replanAfterInterrupt(1L, "我现在要马上处理报税"))
                .hasSize(1)
                .allMatch(task -> Boolean.FALSE.equals(task.getBuffered()));
    }

    @Test
    void shouldBufferInterruptTaskWhenAgentMarksNotUrgent() {
        when(decisionAgent.shouldInsertImmediately("我想刷一会短视频")).thenReturn(false);

        assertThat(scheduleService.replanAfterInterrupt(1L, "我想刷一会短视频")).isEmpty();
    }
}
