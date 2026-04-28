# Risk Hardening Playbook

本手册对应 Step 5，用于压降首周运行风险。

## 1) 提醒时效抖动治理（ISSUE-007）

- 生产默认使用 `application-prod.yml`：
  - `REMINDER_SCAN_AHEAD_MINUTES=15`
  - `REMINDER_MAX_RETRY_ATTEMPTS=3`
  - `REMINDER_RETRY_BASE_MINUTES=1`
- 目标：在任务密集时段，提醒延迟控制在可接受窗口（建议 p95 < 2 分钟）。

## 2) 命令识别与去重误伤治理（ISSUE-008/009）

- 建议每次发布后执行 20 条口语样本回归（开始/完成/推迟/取消/查询）。
- 对于渠道可提供 `externalMessageId` 的场景，强制透传，避免回退 fingerprint 去重。
- 生产建议 `WECHAT_DEDUP_WINDOW_MINUTES=2`，在抗重复与误伤间取平衡。

## 3) AI 降级可观测（ISSUE-010）

- 监控告警规则见 [`deploy/monitoring/prometheus-alert-rules.yml`](../../deploy/monitoring/prometheus-alert-rules.yml)。
- 必看日志关键字：
  - `TA-5201`
  - `TA-5202`
- 值班处置：
  1. 确认上游模型可用性
  2. 观察限流/熔断是否持续开启
  3. 必要时切为保守策略（保持主流程可用）

## 4) 首周 SLO 建议阈值

- 命令成功率 >= 99%
- 提醒成功率 >= 98%
- 健康检查可用性 >= 99.9%
- AI 错误速率（10 分钟窗口）< 5%
