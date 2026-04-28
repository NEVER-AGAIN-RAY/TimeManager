package com.timeagent.scheduler;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.timeagent.common.time.TimeProvider;
import com.timeagent.common.observability.BusinessMetricsService;
import com.timeagent.domain.entity.ReminderOutboxEventEntity;
import com.timeagent.domain.enums.ReminderStage;
import com.timeagent.wechat.WeChatGateway;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReminderOutboxDispatcherTest {

    @Mock
    private ReminderOutboxStateService reminderOutboxStateService;

    @Mock
    private WeChatGateway weChatGateway;

    @Mock
    private ReminderProperties reminderProperties;

    @Mock
    private ReminderRetryPolicy reminderRetryPolicy;

    @Mock
    private TimeProvider timeProvider;

    @Mock
    private BusinessMetricsService businessMetricsService;

    @InjectMocks
    private ReminderOutboxDispatcher dispatcher;

    @Test
    void shouldMarkEventSentWhenGatewaySuccess() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T13:00:00+08:00");
        ReminderOutboxEventEntity event = buildEvent();
        when(timeProvider.now()).thenReturn(now);
        when(reminderOutboxStateService.claimDispatchableEvents(now, 100)).thenReturn(List.of(event));

        dispatcher.dispatch();

        verify(weChatGateway).sendMessage("wx_001", "提醒：任务即将开始 - 写周报");
        verify(reminderOutboxStateService).markSent(1L, now);
    }

    @Test
    void shouldRetryWhenGatewayFailsAndNotReachMaxAttempts() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T13:00:00+08:00");
        ReminderOutboxEventEntity event = buildEvent();
        when(timeProvider.now()).thenReturn(now);
        when(reminderOutboxStateService.claimDispatchableEvents(now, 100)).thenReturn(List.of(event));
        when(reminderRetryPolicy.nextAttempt(0)).thenReturn(1);
        when(reminderRetryPolicy.shouldStop(1, reminderProperties)).thenReturn(false);
        when(reminderRetryPolicy.nextRetryAt(1, now, reminderProperties)).thenReturn(now.plusMinutes(1));
        org.mockito.Mockito.doThrow(new RuntimeException("gateway down")).when(weChatGateway).sendMessage(any(), any());

        dispatcher.dispatch();

        verify(reminderOutboxStateService).persistFailure(any(), org.mockito.ArgumentMatchers.eq(1), org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.eq(now));
        verify(reminderOutboxStateService).markRetry(org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.eq(1), org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.eq(now.plusMinutes(1)));
    }

    @Test
    void shouldMarkDeadWhenGatewayFailsAndReachMaxAttempts() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T13:00:00+08:00");
        ReminderOutboxEventEntity event = buildEvent();
        when(timeProvider.now()).thenReturn(now);
        when(reminderOutboxStateService.claimDispatchableEvents(now, 100)).thenReturn(List.of(event));
        when(reminderRetryPolicy.nextAttempt(0)).thenReturn(3);
        when(reminderRetryPolicy.shouldStop(3, reminderProperties)).thenReturn(true);
        org.mockito.Mockito.doThrow(new RuntimeException("gateway down")).when(weChatGateway).sendMessage(any(), any());

        dispatcher.dispatch();

        verify(reminderOutboxStateService).persistFailure(any(), org.mockito.ArgumentMatchers.eq(3), org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.eq(now));
        verify(reminderOutboxStateService).markDead(org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.eq(3), org.mockito.ArgumentMatchers.anyString());
    }

    private ReminderOutboxEventEntity buildEvent() {
        ReminderOutboxEventEntity event = new ReminderOutboxEventEntity();
        event.setId(1L);
        event.setTaskId(100L);
        event.setWechatId("wx_001");
        event.setStage(ReminderStage.PRE_START);
        event.setDedupKey("100:PRE_START:2026-04-27T13:00:00+08:00");
        event.setMessageBody("提醒：任务即将开始 - 写周报");
        event.setStatus(com.timeagent.domain.enums.ReminderOutboxStatus.PROCESSING);
        event.setAttemptCount(0);
        return event;
    }
}
