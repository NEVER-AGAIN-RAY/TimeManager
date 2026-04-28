package com.timeagent.wechat;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WechatyGateway implements WechatChannelGateway {

    private final WechatInboundMessageService inboundMessageService;
    private final WechatMessageDeliveryService deliveryService;

    @Override
    public WechatChannelType channelType() {
        return WechatChannelType.WECHATY;
    }

    @Override
    public void sendMessage(String wechatId, String content) {
        deliveryService.sendMessage(wechatId, content);
    }

    @Override
    public String handleIncomingMessage(String wechatId, String content, String externalMessageId) {
        String reply = inboundMessageService.handleIncomingMessage(wechatId, content, externalMessageId);
        sendMessage(wechatId, reply);
        return reply;
    }

    @Override
    public boolean isHealthy() {
        return deliveryService.isHealthy();
    }
}
