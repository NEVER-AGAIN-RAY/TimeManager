# WeChat Gateway 切换说明

当前生产推荐通道：`wechaty`。

## 1) 配置项

在 `application.yml` 或环境变量中配置：

- `time-agent.wechat.active-channel`：可选 `wechaty` / `wecom-api`
- `time-agent.wechat.send-max-attempts`：发送最大重试次数（默认 `3`）
- `time-agent.wechat.send-retry-initial-delay-ms`：首次重试等待毫秒（默认 `200`，后续指数退避）

本地环境变量示例：

```bash
export WECHAT_ACTIVE_CHANNEL=wechaty
export WECHAT_SEND_MAX_ATTEMPTS=3
export WECHAT_SEND_RETRY_INITIAL_DELAY_MS=200
```

## 2) 切换操作步骤

1. 修改 `WECHAT_ACTIVE_CHANNEL`（或 `application-*.yml`）；
2. 重启服务；
3. 调用健康检查接口确认通道状态：
  - `GET /actuator/health`
  - 关注 `components.wechatGateway` 的 `status` 和 `activeChannel`。

## 3) 运行与故障策略

- 发送失败自动重试，默认最多 `3` 次；
- 每次重试前触发一次 reconnect；
- 健康检查会暴露以下关键运行状态：
  - `consecutiveSendFailures`
  - `lastSendSuccessAt`
  - `lastSendFailureAt`
  - `lastReconnectAt`

## 4) 验收建议

- 连续 24h 收发压测：记录 `actuator/health` 状态变化；
- 网络抖动演练：观察消息延迟允许但不得静默丢失；
- 通道切换演练：`wechaty -> wecom-api -> wechaty`，确认切换步骤可复现。

