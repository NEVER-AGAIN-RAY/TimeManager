# Replan Engine v1

## 目标

- 支持紧急插单与非紧急缓冲双分支。
- 在当天范围内完成可解释重排。
- 提供冲突检测和失败回退，保证行为可预测。

## 输入模型

- `ReplanRequest`
  - `anchorTime`：当前重排锚点时间
  - `insertImmediately`：是否紧急插入
  - `insertedTask`：插单任务
  - `remainingTasks`：当天剩余任务
  - `fixedSchedules`：固定日程（来自 `fixed_schedule`）

## 规则

- 排序规则：
  - 优先级权重：`CRITICAL > HIGH > MEDIUM > LOW`
  - 截止时间权重：越接近 `anchorTime` 得分越高
  - 同分按原计划开始时间排序
- 约束规则：
  - 任务不能与固定日程重叠
  - 不可移动任务（`movable=false`）不允许被改动
  - 重排结果优先限制在当日

## 冲突类型

- `OVERLAP_FIXED_EVENT`：任务与固定日程冲突
- `NO_AVAILABLE_SLOT_TODAY`：当天无可用时段
- `IMMOVABLE_TASK_BLOCKING`：不可移动任务阻塞排程点

## 回退策略

- 非紧急：`BUFFERED_ONLY`（仅入缓冲区）
- 紧急且冲突：先尝试 `MOVE_MOVABLE_ONLY`
- 仍冲突：`FAILED`，由服务层转换为业务异常

## 可解释输出

`ReplanResult` 包含：

- `insertedImmediately`：是否即时插入
- `fallbackAction`：实际回退动作
- `tasks`：最终任务列表
- `conflicts`：冲突明细
- `summary`：摘要说明

微信回复使用摘要字段补充：

- 影响任务数
- 回退策略
- 首个冲突原因（如存在）