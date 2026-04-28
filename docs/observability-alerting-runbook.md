# Time-Agent 可观测与告警手册（C2）

本文档用于轻量云服务器（阿里云/腾讯云）部署场景下的监控接入、告警阈值与值班排障流程。

## 1. 核心指标（Prometheus）

系统已暴露以下核心业务指标：

- `time_agent_command_total{command_type,result}`：命令总量与成功率
- `time_agent_reminder_dispatch_total{result,stage}`：提醒分发结果（`sent/retry/dead`）
- `time_agent_replan_total{result,fallback_action}`：重排成功/失败与回退策略
- `time_agent_error_code_total{error_code,http_status}`：错误码维度统计
- `ai_call_total` / `ai_call_error_total` / `ai_call_latency_ms`：AI 调用稳定性指标

抓取入口：

- `GET /actuator/prometheus`
- `GET /actuator/health`

## 2. 告警规则

告警规则文件：`deploy/monitoring/prometheus-alert-rules.yml`

已定义：

- `TimeAgentHighErrorRate`
- `TimeAgentReminderDispatchFailure`
- `TimeAgentReplanFailureSpike`
- `TimeAgentAiErrorRateHigh`

## 3. 仪表盘建议（Grafana）

建议建立 4 个面板：

1. **命令成功率**
   - `sum(rate(time_agent_command_total{result="success"}[5m])) / sum(rate(time_agent_command_total[5m]))`
2. **提醒成功率**
   - `sum(rate(time_agent_reminder_dispatch_total{result="sent"}[5m])) / sum(rate(time_agent_reminder_dispatch_total[5m]))`
3. **重排失败率**
   - `sum(rate(time_agent_replan_total{result="failed"}[5m])) / sum(rate(time_agent_replan_total[5m]))`
4. **错误码 TOP N**
   - `topk(10, sum by (error_code) (increase(time_agent_error_code_total[1h])))`

## 4. 值班排障流程（分钟级）

### 4.1 告警：提醒失败升高

1. 看 `time_agent_reminder_dispatch_total{result=~"retry|dead"}` 趋势。
2. 检查微信网关健康：`/actuator/health` + 日志关键字 `Reminder outbox dispatch failed`。
3. 如确认网络抖动，先观察 10 分钟自动恢复；未恢复则切换网关或降级提醒频率。

### 4.2 告警：重排失败率升高

1. 看 `time_agent_replan_total{result="failed"}`。
2. 检查最近任务冲突情况与固定日程数据质量。
3. 必要时通过产品策略暂时提高缓冲比例，减少紧急插单频次。

### 4.3 告警：错误码激增

1. 查询 `topk` 错误码（`time_agent_error_code_total`）。
2. 如果 `TA-5000` 激增，优先检查最近发布变更并考虑回滚。
3. 如果 `TA-530x` 激增，优先排查 AI/网关上游可用性。

## 5. 发布后观测清单（必须执行）

每次发布后 10 分钟内至少确认：

- 健康检查 `UP`
- 命令成功率无明显下降
- 提醒 `dead` 未明显抬升
- 错误码总速率稳定

如任一项异常，按 C1 回滚流程执行 `rollback.sh`。
