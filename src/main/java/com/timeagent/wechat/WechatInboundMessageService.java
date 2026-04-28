package com.timeagent.wechat;

import com.timeagent.common.exception.BizException;
import com.timeagent.common.exception.ErrorCode;
import com.timeagent.common.observability.BusinessMetricsService;
import com.timeagent.common.time.TimeProvider;
import com.timeagent.common.time.UserTimeZoneResolver;
import com.timeagent.domain.entity.UserProfileEntity;
import com.timeagent.repository.UserProfileRepository;
import com.timeagent.wechat.command.CommandBus;
import com.timeagent.wechat.command.CommandExecutionContext;
import com.timeagent.wechat.command.CommandParser;
import com.timeagent.wechat.command.ParsedCommand;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WechatInboundMessageService {

    private final UserProfileRepository userProfileRepository;
    private final CommandParser commandParser;
    private final DialogueOrchestrator dialogueOrchestrator;
    private final CommandBus commandBus;
    private final IncomingMessageDedupService incomingMessageDedupService;
    private final WechatSessionContextService wechatSessionContextService;
    private final TimeProvider timeProvider;
    private final UserTimeZoneResolver userTimeZoneResolver;
    private final BusinessMetricsService businessMetricsService;

    public String handleIncomingMessage(String wechatId, String content, String externalMessageId) {
        long startedAt = System.nanoTime();
        UserProfileEntity user = userProfileRepository.findByWechatId(wechatId)
                .orElseThrow(() -> new BizException(ErrorCode.USER_NOT_FOUND));
        ParsedCommand command = commandParser.parse(content);
        DialogueOrchestrationResult orchestrationResult = dialogueOrchestrator.process(user.getId(), command);
        if (orchestrationResult.immediateReply() != null) {
            businessMetricsService.recordCommand(command.getType() == null ? "UNKNOWN" : command.getType().name(), "clarification");
            String immediateReply = orchestrationResult.immediateReply();
            businessMetricsService.recordCommandLatency(command.getType() == null ? "UNKNOWN" : command.getType().name(),
                    java.time.Duration.ofNanos(System.nanoTime() - startedAt));
            return immediateReply;
        }
        ParsedCommand resolvedCommand = orchestrationResult.commandToExecute();
        if (incomingMessageDedupService.isDuplicateAndRecord(
                user.getId(),
                wechatId,
                externalMessageId,
                resolvedCommand.getRawText(),
                resolvedCommand.getType())) {
            businessMetricsService.recordCommand(resolvedCommand.getType().name(), "duplicate");
            String duplicateReply = "该消息已处理，已忽略重复请求。";
            businessMetricsService.recordCommandLatency(resolvedCommand.getType().name(),
                    java.time.Duration.ofNanos(System.nanoTime() - startedAt));
            return duplicateReply;
        }
        LocalDate currentUserDate =
                LocalDate.ofInstant(timeProvider.now().toInstant(), userTimeZoneResolver.resolveForUser(user.getId()));
        String reply = commandBus.dispatch(new CommandExecutionContext(user.getId(), resolvedCommand, currentUserDate));
        businessMetricsService.recordCommand(resolvedCommand.getType().name(), "success");
        if (resolvedCommand.getTaskTitle() != null && !resolvedCommand.getTaskTitle().isBlank()) {
            wechatSessionContextService.rememberTaskTitle(user.getId(), resolvedCommand.getTaskTitle());
        }
        businessMetricsService.recordCommandLatency(
                resolvedCommand.getType().name(),
                java.time.Duration.ofNanos(System.nanoTime() - startedAt));
        return reply;
    }
}
