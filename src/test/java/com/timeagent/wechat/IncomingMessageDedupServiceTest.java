package com.timeagent.wechat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;

import com.timeagent.common.security.HashingService;
import com.timeagent.common.time.TimeProvider;
import com.timeagent.repository.CommandInboxRepository;
import com.timeagent.wechat.command.CommandType;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class IncomingMessageDedupServiceTest {

    @Mock
    private CommandInboxRepository commandInboxRepository;

    @Mock
    private TimeProvider timeProvider;

    @Mock
    private WechatCommandProperties properties;

    @Mock
    private HashingService hashingService;

    @InjectMocks
    private IncomingMessageDedupService dedupService;

    @Test
    void shouldDetectDuplicateByUniqueConstraintViolation() {
        when(timeProvider.now()).thenReturn(OffsetDateTime.parse("2026-04-27T09:00:20+08:00"));
        when(properties.getDedupWindowMinutes()).thenReturn(1L);
        when(hashingService.sha256Hex(org.mockito.ArgumentMatchers.anyString())).thenReturn("hash");
        doThrow(new DataIntegrityViolationException("duplicate")).when(commandInboxRepository).saveAndFlush(org.mockito.ArgumentMatchers.any());

        boolean duplicated = dedupService.isDuplicateAndRecord(1L, "wx_001", "m001", "开始 写周报", CommandType.START_TASK);

        assertThat(duplicated).isTrue();
    }
}
