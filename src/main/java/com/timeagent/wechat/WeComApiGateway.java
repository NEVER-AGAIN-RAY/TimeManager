package com.timeagent.wechat;

import com.timeagent.common.exception.BizException;
import com.timeagent.common.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class WeComApiGateway implements WechatChannelGateway {

    @Override
    public WechatChannelType channelType() {
        return WechatChannelType.WECOM_API;
    }

    @Override
    public void sendMessage(String wechatId, String content) {
        log.error("WeCom API gateway is not implemented yet, wechatId={}", wechatId);
        throw new BizException(ErrorCode.WECHAT_GATEWAY_UNAVAILABLE, "当前未启用企业微信通道");
    }

    @Override
    public String handleIncomingMessage(String wechatId, String content, String externalMessageId) {
        throw new BizException(ErrorCode.WECHAT_GATEWAY_UNAVAILABLE, "当前未启用企业微信通道");
    }

    @Override
    public boolean isHealthy() {
        return false;
    }
}
