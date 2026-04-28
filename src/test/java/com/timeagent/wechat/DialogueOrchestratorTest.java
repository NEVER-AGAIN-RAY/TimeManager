package com.timeagent.wechat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.timeagent.common.time.TimeProvider;
import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.domain.entity.WechatConversationStateEntity;
import com.timeagent.domain.entity.WechatDisambiguationCandidateEntity;
import com.timeagent.repository.WechatConversationStateRepository;
import com.timeagent.repository.WechatDisambiguationCandidateRepository;
import com.timeagent.service.ScheduleService;
import com.timeagent.wechat.command.CommandType;
import com.timeagent.wechat.command.ParsedCommand;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DialogueOrchestratorTest {

    @Mock
    private WechatConversationStateRepository stateRepository;
    @Mock
    private WechatDisambiguationCandidateRepository candidateRepository;
    @Mock
    private WechatSessionContextService sessionContextService;
    @Mock
    private ScheduleService scheduleService;
    @Mock
    private WechatCommandProperties properties;
    @Mock
    private TimeProvider timeProvider;

    @InjectMocks
    private DialogueOrchestrator orchestrator;

    @Test
    void shouldAskForDisambiguationWhenMultipleCandidatesFound() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T10:00:00+08:00");
        when(timeProvider.now()).thenReturn(now);
        when(properties.getSessionTtlMinutes()).thenReturn(30L);
        when(properties.getDisambiguationCandidateLimit()).thenReturn(3);
        when(stateRepository.findByUserId(1L)).thenReturn(Optional.empty());
        TaskEntity t1 = new TaskEntity();
        t1.setId(11L);
        t1.setTitle("写周报");
        TaskEntity t2 = new TaskEntity();
        t2.setId(12L);
        t2.setTitle("写周报-财务版");
        when(scheduleService.findActiveTaskCandidates(1L, "写周报", 3)).thenReturn(List.of(t1, t2));
        ParsedCommand command = ParsedCommand.builder()
                .type(CommandType.START_TASK)
                .taskTitle("写周报")
                .rawText("开始 写周报")
                .build();

        DialogueOrchestrationResult result = orchestrator.process(1L, command);

        assertThat(result.immediateReply()).contains("请回复序号");
        assertThat(result.commandToExecute()).isNull();
    }

    @Test
    void shouldUseCandidateSelectionWhenPendingDisambiguation() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T10:05:00+08:00");
        when(timeProvider.now()).thenReturn(now);
        WechatConversationStateEntity state = new WechatConversationStateEntity();
        state.setUserId(1L);
        state.setState(DialogueState.NEED_DISAMBIGUATION);
        state.setPendingIntent(CommandType.COMPLETE_TASK);
        state.setPendingActualDurationMinutes(30);
        state.setExpiresAt(now.plusMinutes(5));
        when(stateRepository.findByUserId(1L)).thenReturn(Optional.of(state));
        WechatDisambiguationCandidateEntity candidate = new WechatDisambiguationCandidateEntity();
        candidate.setUserId(1L);
        candidate.setCandidateOrder(2);
        candidate.setTaskTitleSnapshot("写周报-财务版");
        when(candidateRepository.findByUserIdOrderByCandidateOrderAsc(1L)).thenReturn(List.of(candidate));
        ParsedCommand select = ParsedCommand.builder().type(CommandType.UNKNOWN).rawText("2").build();

        DialogueOrchestrationResult result = orchestrator.process(1L, select);

        assertThat(result.immediateReply()).isNull();
        assertThat(result.commandToExecute().getType()).isEqualTo(CommandType.COMPLETE_TASK);
        assertThat(result.commandToExecute().getTaskTitle()).isEqualTo("写周报-财务版");
    }

    @Test
    void shouldUseChineseSelectionPhraseWhenPendingDisambiguation() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T10:05:00+08:00");
        when(timeProvider.now()).thenReturn(now);
        WechatConversationStateEntity state = new WechatConversationStateEntity();
        state.setUserId(1L);
        state.setState(DialogueState.NEED_DISAMBIGUATION);
        state.setPendingIntent(CommandType.START_TASK);
        state.setExpiresAt(now.plusMinutes(5));
        when(stateRepository.findByUserId(1L)).thenReturn(Optional.of(state));
        WechatDisambiguationCandidateEntity c1 = new WechatDisambiguationCandidateEntity();
        c1.setUserId(1L);
        c1.setCandidateOrder(1);
        c1.setTaskTitleSnapshot("写周报");
        WechatDisambiguationCandidateEntity c2 = new WechatDisambiguationCandidateEntity();
        c2.setUserId(1L);
        c2.setCandidateOrder(2);
        c2.setTaskTitleSnapshot("写周报-财务版");
        when(candidateRepository.findByUserIdOrderByCandidateOrderAsc(1L)).thenReturn(List.of(c1, c2));
        ParsedCommand select = ParsedCommand.builder().type(CommandType.UNKNOWN).rawText("我选第二个").build();

        DialogueOrchestrationResult result = orchestrator.process(1L, select);

        assertThat(result.commandToExecute()).isNotNull();
        assertThat(result.commandToExecute().getTaskTitle()).isEqualTo("写周报-财务版");
    }

    @Test
    void shouldResolveContextReferenceForDeferTask() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T10:00:00+08:00");
        when(timeProvider.now()).thenReturn(now);
        when(properties.getDisambiguationCandidateLimit()).thenReturn(3);
        when(stateRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(sessionContextService.resolveTaskTitle(1L, CommandType.DEFER_TASK, null)).thenReturn("写周报");
        TaskEntity task = new TaskEntity();
        task.setId(11L);
        task.setTitle("写周报");
        when(scheduleService.findActiveTaskCandidates(1L, "写周报", 3)).thenReturn(List.of(task));
        ParsedCommand command = ParsedCommand.builder()
                .type(CommandType.DEFER_TASK)
                .taskTitle("那个任务")
                .deferMinutes(15)
                .rawText("那个任务晚点做")
                .build();

        DialogueOrchestrationResult result = orchestrator.process(1L, command);

        assertThat(result.commandToExecute()).isNotNull();
        assertThat(result.commandToExecute().getTaskTitle()).isEqualTo("写周报");
        assertThat(result.commandToExecute().getDeferMinutes()).isEqualTo(15);
    }
}
