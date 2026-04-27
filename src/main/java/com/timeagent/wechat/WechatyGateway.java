package com.timeagent.wechat;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class WechatyGateway implements WeChatGateway {

    @Override
    public void sendMessage(String wechatId, String content) {
        log.info("Send to {} via wechat: {}", wechatId, content);
    }
}
