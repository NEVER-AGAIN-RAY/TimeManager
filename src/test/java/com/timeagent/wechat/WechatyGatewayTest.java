package com.timeagent.wechat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WechatyGatewayTest {

    @Mock
    private WechatInboundMessageService inboundMessageService;

    @Mock
    private WechatMessageDeliveryService deliveryService;

    @InjectMocks
    private WechatyGateway wechatyGateway;

    @Test
    void shouldDelegateSendMessage() {
        wechatyGateway.sendMessage("wx_001", "hello");
        verify(deliveryService).sendMessage("wx_001", "hello");
    }

    @Test
    void shouldHandleIncomingByInboundServiceAndSendReply() {
        when(inboundMessageService.handleIncomingMessage("wx_001", "开始 写周报", "m001")).thenReturn("ok");

        String reply = wechatyGateway.handleIncomingMessage("wx_001", "开始 写周报", "m001");

        assertThat(reply).isEqualTo("ok");
        verify(deliveryService).sendMessage("wx_001", "ok");
    }

    @Test
    void shouldExposeHealthFromDeliveryService() {
        when(deliveryService.isHealthy()).thenReturn(true);
        assertThat(wechatyGateway.isHealthy()).isTrue();
    }
}
