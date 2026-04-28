package com.timeagent.wechat;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

@Component("wechatGateway")
public class WechatGatewayHealthIndicator implements HealthIndicator {

    private final RoutingWeChatGateway routingGateway;
    private final WechatGatewayRuntimeState runtimeState;

    public WechatGatewayHealthIndicator(RoutingWeChatGateway routingGateway, WechatGatewayRuntimeState runtimeState) {
        this.routingGateway = routingGateway;
        this.runtimeState = runtimeState;
    }

    @Override
    public Health health() {
        boolean channelHealthy = routingGateway.isActiveChannelHealthy();
        Health.Builder builder = channelHealthy ? Health.up() : Health.down();
        return builder.withDetail("activeChannel", routingGateway.activeChannelName())
                .withDetail("consecutiveSendFailures", runtimeState.getConsecutiveSendFailures().get())
                .withDetail("lastSendSuccessAt", runtimeState.getLastSendSuccessAt().get())
                .withDetail("lastSendFailureAt", runtimeState.getLastSendFailureAt().get())
                .withDetail("lastReconnectAt", runtimeState.getLastReconnectAt().get())
                .build();
    }
}
