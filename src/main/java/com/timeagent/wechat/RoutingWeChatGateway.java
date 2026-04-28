package com.timeagent.wechat;

import com.timeagent.common.exception.BizException;
import com.timeagent.common.exception.ErrorCode;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Slf4j
@Primary
@Component
public class RoutingWeChatGateway implements WeChatGateway {

    private final Map<WechatChannelType, WechatChannelGateway> channelGateways = new EnumMap<>(WechatChannelType.class);
    private final WechatCommandProperties properties;

    public RoutingWeChatGateway(List<WechatChannelGateway> gateways, WechatCommandProperties properties) {
        this.properties = properties;
        for (WechatChannelGateway gateway : gateways) {
            channelGateways.put(gateway.channelType(), gateway);
        }
    }

    @Override
    public void sendMessage(String wechatId, String content) {
        resolveActiveGateway().sendMessage(wechatId, content);
    }

    @Override
    public String handleIncomingMessage(String wechatId, String content, String externalMessageId) {
        return resolveActiveGateway().handleIncomingMessage(wechatId, content, externalMessageId);
    }

    public String activeChannelName() {
        return resolveActiveChannel().name();
    }

    public boolean isActiveChannelHealthy() {
        return resolveActiveGateway().isHealthy();
    }

    private WechatChannelGateway resolveActiveGateway() {
        WechatChannelType channelType = resolveActiveChannel();
        WechatChannelGateway gateway = channelGateways.get(channelType);
        if (gateway == null) {
            log.error("Configured channel={} but no gateway bean found", channelType);
            throw new BizException(ErrorCode.WECHAT_GATEWAY_UNAVAILABLE, "微信网关未正确配置: " + channelType);
        }
        return gateway;
    }

    private WechatChannelType resolveActiveChannel() {
        try {
            return WechatChannelType.fromConfig(properties.getActiveChannel());
        } catch (IllegalArgumentException ex) {
            throw new BizException(ErrorCode.WECHAT_GATEWAY_UNAVAILABLE, ex.getMessage());
        }
    }
}
