package com.timeagent.wechat;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class LoggingWechatyTransportClient implements WechatyTransportClient {

    @Override
    public void sendText(String wechatId, String content) {
        log.info("Send to {} via wechaty: {}", wechatId, content);
    }

    @Override
    public void reconnect() {
        log.warn("Wechaty transport reconnect triggered");
    }
}
