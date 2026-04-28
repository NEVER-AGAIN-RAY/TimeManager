package com.timeagent.wechat;

import com.timeagent.common.time.TimeProvider;
import java.time.OffsetDateTime;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Getter
@Component
@RequiredArgsConstructor
public class WechatGatewayRuntimeState {

    private final TimeProvider timeProvider;
    private final AtomicReference<OffsetDateTime> lastSendSuccessAt = new AtomicReference<>();
    private final AtomicReference<OffsetDateTime> lastSendFailureAt = new AtomicReference<>();
    private final AtomicReference<OffsetDateTime> lastReconnectAt = new AtomicReference<>();
    private final AtomicInteger consecutiveSendFailures = new AtomicInteger(0);

    public void recordSendSuccess() {
        lastSendSuccessAt.set(timeProvider.now());
        consecutiveSendFailures.set(0);
    }

    public void recordSendFailure() {
        lastSendFailureAt.set(timeProvider.now());
        consecutiveSendFailures.incrementAndGet();
    }

    public void recordReconnect() {
        lastReconnectAt.set(timeProvider.now());
    }
}
