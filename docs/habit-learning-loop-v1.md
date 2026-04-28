# Habit Learning Loop v1

## 目标

- 在任务完成后记录真实执行反馈。
- 使用向量检索历史相似任务，生成预计时长建议。
- 同步更新任务预计时长与用户学习参数，实现闭环优化。

## 流程

1. `completeTask` 成功后触发 `LearningFeedbackService`。
2. 计算效率偏差：
  - `durationRatio = actual / planned`
  - `efficiencyScore = 100 / durationRatio`（20~180 限幅）
3. 构造任务语义文本并调用 embedding 接口。
4. 将反馈写入 `memory_feedback`。
5. 基于 pgvector 查询同用户相似样本 topK，聚合建议时长。
6. 当样本达到阈值（>=3）时，更新未来同名任务预计时长（单次调整 ±20% 限幅）。
7. 更新用户学习参数：
  - `efficiency_factor`
  - `learning_sample_count`
  - `last_learning_at`

## 写回规则

- 强修正阈值：`similarityCount >= 3`
- 任务时长调整：`adjustedDuration(current, suggested, 0.8, 1.2)`
- 用户效率因子更新：
  - 首样本：`newFactor = durationRatio`
  - 后续样本：`newFactor = oldFactor * 0.8 + durationRatio * 0.2`

## 降级策略

- 学习链路失败不阻断任务完成主流程。
- embedding 失败记录 `TA-5201` 语义日志并跳过学习写回。
- 向量检索失败记录 `TA-5202` 语义日志并仅保留基础反馈写入。

## 关键配置

- `time-agent.learning.embedding-model`：embedding 模型名，默认 `text-embedding-3-small`
- `spring.ai.openai.base-url`：模型服务地址
- `spring.ai.openai.api-key`：模型调用密钥