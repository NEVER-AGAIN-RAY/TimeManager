# Time-Agent

一个面向个人开发者的 24 小时全自动 AI 时间管家系统，目标是作为用户的“外部前额叶”，实现计划制定、打断重排、主动提醒与效率学习闭环。

## 1. 项目目标

- 与现实时钟强绑定，自动管理全天时间片。
- 接收微信语音/文本打断请求，进行优先级判断与动态重排。
- 主动推送任务开始前、执行中、结束后的提醒。
- 记录计划时长与实际时长，持续学习用户效率模型。

## 2. 技术栈

- Java 21
- Spring Boot 3.x
- Spring AI（OpenAI-Compatible，接入 DeepSeek）
- Wechaty Java（微信托管入口）
- PostgreSQL + pgvector
- Quartz / Spring Scheduling
- JUnit 5 + Mockito

## 3. 架构图

```mermaid
flowchart LR
    User[用户] -->|微信语音/文本| WX[Wechaty Gateway]
    WX --> C[Schedule Controller]
    C --> S[Schedule Service]
    S --> A[Decision Agent<br/>DeepSeek via Spring AI]
    S --> R1[Task Repository]
    S --> R2[Memory Repository]
    S --> R3[User Repository]
    R1 --> DB[(PostgreSQL)]
    R2 --> DB
    R3 --> DB
    DB --> V[pgvector]
    SCH[Reminder Scheduler] --> S
    S --> WX
```



## 4. 分层规范

- `controller`: 对外 API 与输入校验。
- `service`: 业务编排与重排逻辑。
- `repository`: 数据访问层（JPA）。
- `agent`: AI 决策层（与业务解耦）。
- `wechat`: 微信收发网关层。
- `scheduler`: 主动提醒与定时编排。
- `domain`: 实体与枚举模型。

## 5. 开发指南

### 5.1 运行环境

- JDK 21+
- Maven 3.9+
- PostgreSQL 15+（安装 `pgvector` 扩展）

### 5.2 本地启动

1. 创建数据库：
  - `CREATE DATABASE time_agent;`
  - `CREATE USER time_agent WITH PASSWORD 'change_me';`
2. 配置环境变量：
  - `DEEPSEEK_API_KEY=your_key`
3. 启动应用：
  - `mvn spring-boot:run`

### 5.3 分支与提交规范（强制）

- 采用 Simplified GitFlow：
  - 新功能：`feat/<feature-name>`
  - 修复：`fix/<bug-name>`
- Commit Message 必须遵循 Conventional Commits：
  - `feat(ai): add interrupt priority policy`
  - `test(schedule): cover urgent interrupt replanning`

### 5.4 测试规范

- 核心逻辑必须单元测试覆盖：
  - 时间重排算法
  - 打断优先级判断
  - 记忆反馈计算
- 测试框架：
  - JUnit 5
  - Mockito

## 6. 数据库核心表（初版）

- `user_profile`: 用户基础信息、时区、启用状态。
- `task_plan`: 计划任务、优先级、状态、计划/实际时长。
- `memory_feedback`: 任务执行反馈、效率评分、向量记忆。

详细 DDL 见：

- `src/main/resources/db/migration/V1__init_core_tables.sql`
- `docs/database/core-ddl.sql`

## 7. 下一步建议

- 创建分支：`feat/interrupt-replanning-engine`
- 实现可插拔重排策略（贪心 + 优先级 + 截止时间约束）。
- 增加微信消息事件到任务命令解析器（文本/语音转文本统一入口）。

## 8. 变更记录与风险跟踪（强制）

- 版本变更记录：`CHANGELOG.md`
- 已知问题与潜在风险：`docs/known-issues.md`

每次版本更新必须同步维护上述文档，至少记录：

- 本次解决的问题或修复的 bug；
- 仍可能出现的 bug、风险与后续处理计划。

