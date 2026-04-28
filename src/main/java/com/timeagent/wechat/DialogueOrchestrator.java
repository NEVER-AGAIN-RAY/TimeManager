package com.timeagent.wechat;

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
import java.util.Locale;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class DialogueOrchestrator {

    private final WechatConversationStateRepository stateRepository;
    private final WechatDisambiguationCandidateRepository candidateRepository;
    private final WechatSessionContextService sessionContextService;
    private final ScheduleService scheduleService;
    private final WechatCommandProperties properties;
    private final TimeProvider timeProvider;

    @Transactional
    public DialogueOrchestrationResult process(Long userId, ParsedCommand command) {
        OffsetDateTime now = timeProvider.now();
        Optional<WechatConversationStateEntity> maybeState = stateRepository.findByUserId(userId);
        if (maybeState.isPresent()) {
            WechatConversationStateEntity state = maybeState.get();
            if (state.getExpiresAt().isBefore(now)) {
                clearPending(userId);
            } else if (state.getState() == DialogueState.NEED_DISAMBIGUATION) {
                DialogueOrchestrationResult followup = handleDisambiguationReply(userId, command, state);
                if (followup != null) {
                    return followup;
                }
            }
        }

        String resolvedTitle = resolveTaskReference(userId, command.getType(), command.getTaskTitle());
        ParsedCommand normalized = copyWithTaskTitle(command, resolvedTitle);

        if (requiresTaskName(normalized.getType()) && (normalized.getTaskTitle() == null || normalized.getTaskTitle().isBlank())) {
            return DialogueOrchestrationResult.immediate("请补充任务名，例如：开始 写周报 或 完成 写周报 35");
        }

        if (!requiresTaskDisambiguation(normalized.getType())) {
            return DialogueOrchestrationResult.execute(normalized);
        }

        List<TaskEntity> candidates = scheduleService.findActiveTaskCandidates(
                userId,
                normalized.getTaskTitle(),
                properties.getDisambiguationCandidateLimit());
        if (candidates.isEmpty()) {
            return DialogueOrchestrationResult.immediate("未找到匹配任务，请确认任务名后重试。");
        }
        if (candidates.size() == 1) {
            return DialogueOrchestrationResult.execute(copyWithTaskTitle(normalized, candidates.get(0).getTitle()));
        }

        saveDisambiguationState(userId, normalized, candidates, now);
        return DialogueOrchestrationResult.immediate(buildDisambiguationPrompt(candidates));
    }

    private DialogueOrchestrationResult handleDisambiguationReply(
            Long userId,
            ParsedCommand incoming,
            WechatConversationStateEntity state) {
        List<WechatDisambiguationCandidateEntity> candidates =
                candidateRepository.findByUserIdOrderByCandidateOrderAsc(userId);
        if (candidates.isEmpty()) {
            clearPending(userId);
            return DialogueOrchestrationResult.immediate("候选任务已失效，请重新输入指令。");
        }
        WechatDisambiguationCandidateEntity selectedCandidate = selectCandidate(incoming.getRawText(), candidates);
        if (selectedCandidate == null) {
            return DialogueOrchestrationResult.immediate("请回复候选序号，例如：1 或 第2个。");
        }
        ParsedCommand resolved = ParsedCommand.builder()
                .type(state.getPendingIntent())
                .taskTitle(selectedCandidate.getTaskTitleSnapshot())
                .actualDurationMinutes(state.getPendingActualDurationMinutes())
                .deferMinutes(state.getPendingDeferMinutes())
                .rawText(incoming.getRawText())
                .build();
        clearPending(userId);
        return DialogueOrchestrationResult.execute(resolved);
    }

    private String resolveTaskReference(Long userId, CommandType type, String taskTitle) {
        if (!requiresTaskName(type)) {
            return taskTitle;
        }
        if (taskTitle == null || taskTitle.isBlank()) {
            return sessionContextService.resolveTaskTitle(userId, type, taskTitle);
        }
        if (isContextReference(taskTitle)) {
            return sessionContextService.resolveTaskTitle(userId, type, null);
        }
        return taskTitle;
    }

    private void saveDisambiguationState(
            Long userId,
            ParsedCommand command,
            List<TaskEntity> candidates,
            OffsetDateTime now) {
        WechatConversationStateEntity state = stateRepository.findByUserId(userId).orElseGet(WechatConversationStateEntity::new);
        state.setUserId(userId);
        state.setState(DialogueState.NEED_DISAMBIGUATION);
        state.setPendingIntent(command.getType());
        state.setPendingTaskHint(command.getTaskTitle());
        state.setPendingActualDurationMinutes(command.getActualDurationMinutes());
        state.setPendingDeferMinutes(command.getDeferMinutes());
        state.setExpiresAt(now.plusMinutes(properties.getSessionTtlMinutes()));
        stateRepository.save(state);

        candidateRepository.deleteByUserId(userId);
        for (int i = 0; i < candidates.size(); i++) {
            TaskEntity task = candidates.get(i);
            WechatDisambiguationCandidateEntity candidate = new WechatDisambiguationCandidateEntity();
            candidate.setUserId(userId);
            candidate.setCandidateOrder(i + 1);
            candidate.setTaskId(task.getId());
            candidate.setTaskTitleSnapshot(task.getTitle());
            candidateRepository.save(candidate);
        }
    }

    private String buildDisambiguationPrompt(List<TaskEntity> candidates) {
        StringBuilder sb = new StringBuilder("我找到了多个匹配任务，请回复序号：\n");
        for (int i = 0; i < candidates.size(); i++) {
            sb.append(i + 1).append(". ").append(candidates.get(i).getTitle()).append("\n");
        }
        return sb.toString().trim();
    }

    private Integer extractSelection(String text) {
        if (text == null) {
            return null;
        }
        String normalized = text.trim().replaceAll("\\s+", "");
        if (normalized.matches("^\\d+$")) {
            return Integer.parseInt(normalized);
        }
        if (normalized.matches("^第\\d+个$")) {
            return Integer.parseInt(normalized.replaceAll("[^0-9]", ""));
        }
        if (normalized.matches("^(第)?[一二三四五六七八九十](个|项)?$")) {
            return chineseNumeralToInt(normalized.replaceAll("[第个项]", ""));
        }
        String withoutPrefix = normalized.replaceFirst("^(我选|就选|选|我想选)", "");
        if (withoutPrefix.matches("^第?\\d+(个|项)?$")) {
            return Integer.parseInt(withoutPrefix.replaceAll("[^0-9]", ""));
        }
        if (withoutPrefix.matches("^第?[一二三四五六七八九十](个|项)?$")) {
            return chineseNumeralToInt(withoutPrefix.replaceAll("[第个项]", ""));
        }
        return null;
    }

    private WechatDisambiguationCandidateEntity selectCandidate(
            String rawReply,
            List<WechatDisambiguationCandidateEntity> candidates) {
        Integer selectedIndex = extractSelection(rawReply);
        if (selectedIndex != null) {
            Optional<WechatDisambiguationCandidateEntity> byOrder = candidates.stream()
                    .filter(item -> item.getCandidateOrder() != null && item.getCandidateOrder().equals(selectedIndex))
                    .findFirst();
            if (byOrder.isPresent()) {
                return byOrder.get();
            }
        }
        if (rawReply == null || rawReply.isBlank()) {
            return null;
        }
        String normalizedReply = rawReply.trim().toLowerCase(Locale.ROOT);
        return candidates.stream()
                .filter(item -> item.getTaskTitleSnapshot() != null)
                .filter(item -> normalizedReply.contains(item.getTaskTitleSnapshot().toLowerCase(Locale.ROOT)))
                .findFirst()
                .orElse(null);
    }

    private int chineseNumeralToInt(String text) {
        return switch (text) {
            case "一" -> 1;
            case "二" -> 2;
            case "三" -> 3;
            case "四" -> 4;
            case "五" -> 5;
            case "六" -> 6;
            case "七" -> 7;
            case "八" -> 8;
            case "九" -> 9;
            case "十" -> 10;
            default -> -1;
        };
    }

    private boolean isContextReference(String taskTitle) {
        return "它".equals(taskTitle)
                || "刚才那个".equals(taskTitle)
                || "上一个".equals(taskTitle)
                || "那个任务".equals(taskTitle)
                || "这个任务".equals(taskTitle)
                || "刚刚那个".equals(taskTitle);
    }

    private void clearPending(Long userId) {
        candidateRepository.deleteByUserId(userId);
        stateRepository.findByUserId(userId).ifPresent(stateRepository::delete);
    }

    private boolean requiresTaskName(CommandType type) {
        return type == CommandType.START_TASK
                || type == CommandType.COMPLETE_TASK
                || type == CommandType.DEFER_TASK
                || type == CommandType.CANCEL_TASK;
    }

    private boolean requiresTaskDisambiguation(CommandType type) {
        return requiresTaskName(type);
    }

    private ParsedCommand copyWithTaskTitle(ParsedCommand command, String taskTitle) {
        return ParsedCommand.builder()
                .type(command.getType())
                .taskTitle(taskTitle)
                .actualDurationMinutes(command.getActualDurationMinutes())
                .deferMinutes(command.getDeferMinutes())
                .rawText(command.getRawText())
                .build();
    }
}
