# Agent Governance v1

本文档定义 Time-Agent 在 Phase 5 的 AI 工程化治理基线，目标是提升模型调用稳定性、可观测性、可控性。

## 1. 统一调用入口

- 统一入口：`AiGateway`。
- 当前接入能力：`EMBEDDING`（`OpenAiEmbeddingService`）。
- 业务层（如学习闭环）不直接处理重试/熔断/限流细节。

## 2. 稳定性治理策略

- 超时：`time-agent.ai.governance.timeout`（默认 `8s`）。
- 重试：指数退避，默认 `2` 次。
- 熔断：失败率阈值 + 滑动窗口控制。
- 限流：按时间窗限制请求速率。
- 降级：治理触发失败后返回降级错误码，由调用方做 best-effort 处理，避免阻断主流程。

错误码：

- `TA-5301`：AI 调用超时
- `TA-5302`：AI 调用熔断中
- `TA-5303`：AI 调用触发限流
- `TA-5304`：AI 上游服务异常
- `TA-5305`：AI 调用已降级

## 3. 可观测性指标

- `ai_call_total`：调用总量（按 provider/model/capability/result 维度）。
- `ai_call_latency_ms`：调用耗时。
- `ai_call_error_total`：错误总量（按 error_code 维度）。
- `ai_call_cost_estimated`：估算成本（默认按配置常量记录）。

## 4. 决策日志与隐私

- 统一输出字段：`requestId`、`capability`、`provider`、`model`、`templateKey`、`templateVersion`、`inputHash`、`result`、`errorCode`、`latencyMs`。
- 不记录用户原文与敏感上下文，统一使用摘要哈希（`inputHash`）。

## 5. Prompt 模板版本化

- 目录规范：`src/main/resources/prompts/<domain>/<template>/<version>.md`
- 加载组件：`PromptTemplateRegistry`
- 默认版本：`v1`（未指定版本时回退）
