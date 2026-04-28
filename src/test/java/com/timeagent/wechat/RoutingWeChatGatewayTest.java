package com.timeagent.wechat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.timeagent.common.exception.BizException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RoutingWeChatGatewayTest {

    @Mock
    private WechatCommandProperties properties;

    @Mock
    private WechatChannelGateway wechatyGateway;

    @Mock
    private WechatChannelGateway weComGateway;

    @Test
    void shouldRouteByConfiguredChannel() {
        when(wechatyGateway.channelType()).thenReturn(WechatChannelType.WECHATY);
        when(weComGateway.channelType()).thenReturn(WechatChannelType.WECOM_API);
        when(properties.getActiveChannel()).thenReturn("wechaty");
        when(wechatyGateway.handleIncomingMessage("u001", "开始 写周报", "m001")).thenReturn("ok");
        RoutingWeChatGateway gateway = new RoutingWeChatGateway(List.of(wechatyGateway, weComGateway), properties);

        String reply = gateway.handleIncomingMessage("u001", "开始 写周报", "m001");

        assertThat(reply).isEqualTo("ok");
        verify(wechatyGateway).handleIncomingMessage("u001", "开始 写周报", "m001");
    }

    @Test
    void shouldThrowWhenChannelIsInvalid() {
        when(wechatyGateway.channelType()).thenReturn(WechatChannelType.WECHATY);
        when(properties.getActiveChannel()).thenReturn("invalid-channel");
        RoutingWeChatGateway gateway = new RoutingWeChatGateway(List.of(wechatyGateway), properties);

        assertThatThrownBy(() -> gateway.sendMessage("u001", "hello")).isInstanceOf(BizException.class);
    }
}
