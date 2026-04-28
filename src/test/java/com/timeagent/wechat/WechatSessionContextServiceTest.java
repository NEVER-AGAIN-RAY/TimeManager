package com.timeagent.wechat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.timeagent.common.time.TimeProvider;
import com.timeagent.domain.entity.WechatSessionContextEntity;
import com.timeagent.repository.WechatSessionContextRepository;
import com.timeagent.wechat.command.CommandType;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WechatSessionContextServiceTest {

    @Mock
    private WechatSessionContextRepository repository;

    @Mock
    private TimeProvider timeProvider;

    @Mock
    private WechatCommandProperties properties;

    @InjectMocks
    private WechatSessionContextService service;

    @Test
    void shouldFallbackToRecentTaskTitle() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T09:00:00+08:00");
        WechatSessionContextEntity context = new WechatSessionContextEntity();
        context.setUserId(1L);
        context.setLastTaskTitle("写周报");
        context.setUpdatedAt(now.minusMinutes(5));
        when(repository.findByUserId(1L)).thenReturn(Optional.of(context));
        when(timeProvider.now()).thenReturn(now);
        when(properties.getSessionTtlMinutes()).thenReturn(30L);

        String title = service.resolveTaskTitle(1L, CommandType.START_TASK, null);

        assertThat(title).isEqualTo("写周报");
    }

    @Test
    void shouldFallbackForDeferCommandToo() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T09:00:00+08:00");
        WechatSessionContextEntity context = new WechatSessionContextEntity();
        context.setUserId(1L);
        context.setLastTaskTitle("写方案");
        context.setUpdatedAt(now.minusMinutes(3));
        when(repository.findByUserId(1L)).thenReturn(Optional.of(context));
        when(timeProvider.now()).thenReturn(now);
        when(properties.getSessionTtlMinutes()).thenReturn(30L);

        String title = service.resolveTaskTitle(1L, CommandType.DEFER_TASK, null);

        assertThat(title).isEqualTo("写方案");
    }
}
