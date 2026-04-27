package com.timeagent.wechat;

public interface WeChatGateway {

    void sendMessage(String wechatId, String content);
}
