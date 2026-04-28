package com.timeagent.wechat;

public interface WechatChannelGateway {

    WechatChannelType channelType();

    void sendMessage(String wechatId, String content);

    String handleIncomingMessage(String wechatId, String content, String externalMessageId);

    default boolean isHealthy() {
        return true;
    }
}
