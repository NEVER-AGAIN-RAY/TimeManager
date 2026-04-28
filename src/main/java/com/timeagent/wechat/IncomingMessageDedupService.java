package com.timeagent.wechat;

import com.timeagent.common.time.TimeProvider;
import com.timeagent.common.security.HashingService;
import com.timeagent.domain.entity.CommandInboxEntity;
import com.timeagent.repository.CommandInboxRepository;
import com.timeagent.wechat.command.CommandType;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class IncomingMessageDedupService {

    private final CommandInboxRepository commandInboxRepository;
    private final TimeProvider timeProvider;
    private final WechatCommandProperties properties;
    private final HashingService hashingService;

    public boolean isDuplicateAndRecord(
            Long userId,
            String wechatId,
            String externalMessageId,
            String rawText,
            CommandType commandType) {
        OffsetDateTime now = timeProvider.now();
        long window = Math.max(1, properties.getDedupWindowMinutes());
        OffsetDateTime minuteSlot = now.truncatedTo(ChronoUnit.MINUTES);
        long minute = minuteSlot.getMinute();
        long alignedMinute = minute - (minute % window);
        OffsetDateTime bucketStart = minuteSlot.withMinute((int) alignedMinute);
        String fingerprint = hashingService.sha256Hex(wechatId + "|" + (rawText == null ? "" : rawText.trim()) + "|" + bucketStart);
        CommandInboxEntity inbox = new CommandInboxEntity();
        inbox.setUserId(userId);
        inbox.setWechatId(wechatId);
        inbox.setExternalMessageId((externalMessageId == null || externalMessageId.isBlank()) ? null : externalMessageId);
        inbox.setMessageFingerprint(fingerprint);
        inbox.setCommandType(commandType);
        inbox.setBucketStart(bucketStart);
        try {
            commandInboxRepository.saveAndFlush(inbox);
            return false;
        } catch (DataIntegrityViolationException ex) {
            return true;
        }
    }

}
