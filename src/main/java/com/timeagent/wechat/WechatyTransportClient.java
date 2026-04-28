package com.timeagent.wechat;

public interface WechatyTransportClient {

    void sendText(String wechatId, String content);

    default void reconnect() {}
}
