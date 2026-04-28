package com.timeagent.wechat;

public interface WeChatGateway {

    void sendMessage(String wechatId, String content);

    default String handleIncomingMessage(String wechatId, String content) {
        return handleIncomingMessage(wechatId, content, null);
    }

    String handleIncomingMessage(String wechatId, String content, String externalMessageId);
}
