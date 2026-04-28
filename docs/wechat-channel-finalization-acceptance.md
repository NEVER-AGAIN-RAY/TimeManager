# Wechaty 通道定型：验证与验收手册

本手册用于完成你当前 P0 任务的验收：

- 连续 24h 发送/接收测试通过
- 网络抖动下不静默丢消息（允许延迟）
- 网关切换有清晰操作文档

## 1. 验收前准备

### 1.1 环境变量

确保当前使用 Wechaty 通道：

```bash
export WECHAT_ACTIVE_CHANNEL=wechaty
export WECHAT_SEND_MAX_ATTEMPTS=3
export WECHAT_SEND_RETRY_INITIAL_DELAY_MS=200
```

### 1.2 启动应用

```bash
JAVA_HOME="/Users/lei/Desktop/TimeManager/.jdks/jdk-21.0.10+7/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" mvn -Dmaven.repo.local=.m2 spring-boot:run
```

### 1.3 验证网关健康

```bash
curl -s http://127.0.0.1:8080/actuator/health
```

通过标准（关键）：

- `components.wechatGateway.status = UP`
- `components.wechatGateway.details.activeChannel = WECHATY`

## 2. 自动化验收脚本（推荐）

脚本：`scripts/wechat_acceptance_runner.py`

能力：

- 周期发送 debug 消息
- 自动注入重复消息（duplicate）
- 自动注入乱序消息（out_of_order）
- 每轮采集 `/actuator/health`
- 生成最终报告并按验收规则返回退出码

### 2.1 先跑 10 分钟冒烟

```bash
python3 scripts/wechat_acceptance_runner.py \
  --base-url http://127.0.0.1:8080 \
  --wechat-id wx_001 \
  --duration-minutes 10 \
  --interval-seconds 5 \
  --duplicate-every 5 \
  --disorder-every 7
```

### 2.2 再跑 24 小时正式验收

```bash
python3 scripts/wechat_acceptance_runner.py \
  --base-url http://127.0.0.1:8080 \
  --wechat-id wx_001 \
  --duration-minutes 1440 \
  --interval-seconds 10 \
  --duplicate-every 6 \
  --disorder-every 9
```

输出目录默认：`tmp/wechat-acceptance`

- `report-*.json`：最终验收结论
- `samples-*.jsonl`：每条消息结果
- `health-*.jsonl`：每轮健康状态快照

## 3. 如何做“网络抖动”验证（你要做的实操）

自动化脚本负责发现“是否静默丢失”；抖动注入建议在跑 24h 时人工做 3 次：

### 3.1 抖动动作建议（macOS）

可使用系统工具 **Network Link Conditioner**（开发者常用）：

1. 开启后选择高丢包/高延迟配置（如 Very Bad Network）
2. 保持 3~5 分钟
3. 恢复到正常网络

建议在 24h 内做三次（例如第 2 小时、第 8 小时、第 20 小时）。

### 3.2 观察点

抖动窗口内你应看到：

- 发送延迟上升（`latency_ms_p95` 增大）
- 失败重试日志出现（WARN）
- 健康快照可能短暂波动
- **最终 `silent_loss = 0`（这是硬性验收）**

## 4. 重复/乱序消息验收标准

脚本内置重复与乱序注入，重点看 `report-*.json`：

- `duplicate_expected == duplicate_confirmed`（重复消息被识别处理）
- `silent_loss == 0`（不允许静默丢失）
- `request_success_rate_ge_99pct = true`（建议达标）

## 5. 网关切换验收（文档与实操）

切换文档见：`docs/wechat-gateway-switching.md`

最小验收流程：

1. `WECHAT_ACTIVE_CHANNEL=wecom-api` 启动，确认健康 `DOWN`（占位实现）
2. 切回 `WECHAT_ACTIVE_CHANNEL=wechaty` 重启
3. 确认健康恢复 `UP`，并可正常收发

这一步用于证明“通道可切换且操作清晰可复现”。

## 6. 最终是否通过（你就看这 4 条）

当以下全部满足，可以判定 A1 验收通过：

1. 24h 报告 `all_passed = true`
2. 抖动窗口期间 `silent_loss = 0`
3. 重复消息判定成功（`duplicate_expected == duplicate_confirmed`）
4. 通道切换演练有记录且成功恢复 Wechaty

