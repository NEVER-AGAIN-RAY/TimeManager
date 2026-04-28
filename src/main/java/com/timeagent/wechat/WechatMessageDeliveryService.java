package com.timeagent.wechat;

import com.timeagent.common.exception.BizException;
import com.timeagent.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class WechatMessageDeliveryService {

    private final WechatCommandProperties properties;
    private final WechatyTransportClient transportClient;
    private final WechatGatewayRuntimeState runtimeState;

    public void sendMessage(String wechatId, String content) {
        RuntimeException lastError = null;
        long delayMs = properties.getSendRetryInitialDelayMs();
        int maxAttempts = properties.getSendMaxAttempts();
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                if (attempt > 1) {
                    runtimeState.recordReconnect();
                    transportClient.reconnect();
                }
                transportClient.sendText(wechatId, content);
                runtimeState.recordSendSuccess();
                return;
            } catch (RuntimeException ex) {
                lastError = ex;
                runtimeState.recordSendFailure();
                log.warn("Wechaty send failed, attempt={}/{}, wechatId={}", attempt, maxAttempts, wechatId, ex);
                if (attempt < maxAttempts) {
                    sleep(delayMs);
                    delayMs = delayMs * 2;
                }
            }
        }
        throw new BizException(ErrorCode.WECHAT_GATEWAY_UNAVAILABLE, "消息发送失败，请稍后重试: " + lastError.getMessage());
    }

    public boolean isHealthy() {
        return runtimeState.getConsecutiveSendFailures().get() < properties.getSendMaxAttempts();
    }

    private void sleep(long delayMs) {
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new BizException(ErrorCode.WECHAT_GATEWAY_UNAVAILABLE, "发送重试被中断");
        }
    }
}
