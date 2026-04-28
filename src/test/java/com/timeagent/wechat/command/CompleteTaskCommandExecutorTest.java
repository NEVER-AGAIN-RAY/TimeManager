package com.timeagent.wechat.command;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.service.ScheduleService;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CompleteTaskCommandExecutorTest {

    @Mock
    private ScheduleService scheduleService;

    @InjectMocks
    private CompleteTaskCommandExecutor executor;

    @Test
    void shouldAppendLearningExplanationWhenAvailable() {
        ParsedCommand command = ParsedCommand.builder()
                .type(CommandType.COMPLETE_TASK)
                .taskTitle("写周报")
                .actualDurationMinutes(35)
                .rawText("完成 写周报 35")
                .build();
        CommandExecutionContext context = new CommandExecutionContext(1L, command, LocalDate.of(2026, 4, 27));
        TaskEntity task = new TaskEntity();
        task.setId(10L);
        task.setTitle("写周报");
        when(scheduleService.completeTask(1L, "写周报", 35)).thenReturn(task);
        when(scheduleService.latestLearningExplanation(10L)).thenReturn("参考同类任务3条，建议40分钟");

        String reply = executor.execute(context);

        assertThat(reply).contains("任务已完成：写周报").contains("学习建议：参考同类任务3条");
    }
}
