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
- Spring AI（OpenAI-Compatible，可切换多家模型服务）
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
    S --> A[Decision Agent<br/>OpenAI-Compatible LLM]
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
  - `TIME_AGENT_AI_PROVIDER_NAME=openai-compatible`
  - `TIME_AGENT_AI_BASE_URL=https://api.deepseek.com`
  - `TIME_AGENT_AI_API_KEY=your_key`
  - `TIME_AGENT_CHAT_MODEL=deepseek-chat`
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

### 5.5 本地 JDK21 一键跑测试

如果本机 Maven 默认绑定到非 JDK21（例如 17/25），可直接在项目目录执行：

```bash
JAVA_HOME="/Users/lei/Desktop/TimeManager/.jdks/jdk-21.0.10+7/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" mvn -Dmaven.repo.local=.m2 clean test
```

说明：

- `JAVA_HOME` 显式指定项目内 JDK21；
- `.m2` 使用项目本地仓库，避免污染全局 Maven 缓存；
- 若 `.jdks/jdk-21.0.10+7` 不存在，先下载并解压 JDK21 到该目录。

## 6. MVP 完成定义（DoD）

- **主链路可运行**：微信文本消息可触发插单/开始/完成/查询，返回明确回执。
- **重排可验证**：紧急插单会落入当前时间窗并顺延后续任务；非紧急插单进入缓冲。
- **提醒可触达**：开始前、进行中、结束后提醒可按规则触发，且具备幂等去重。
- **失败可兜底**：AI 判定异常时自动降级到规则判定并记录日志，不阻断主流程。
- **质量可回归**：核心服务与命令解析具备单测，`mvn clean test` 可稳定通过。

## 7. 任务状态机与插单规则

### 7.1 任务状态机

- `PLANNED`：已排期，等待开始。
- `IN_PROGRESS`：执行中，可触发进行中提醒。
- `COMPLETED`：执行完成，写入实际时长。
- `DEFERRED`：进入缓冲区，待后续重新排期。
- `CANCELLED`：取消，不再参与调度。

状态流转约束：

- `PLANNED -> IN_PROGRESS`：收到“开始 <任务名>”命令；
- `IN_PROGRESS -> COMPLETED`：收到“完成 <任务名> [实际分钟]”命令；
- `PLANNED -> DEFERRED`：判定为非紧急插单导致顺延；
- 任意状态 `-> CANCELLED`：显式取消命令（MVP 预留）。

### 7.2 插单优先级矩阵（MVP）

- 关键词命中 `紧急/马上/立即/urgent/asap`：按紧急插单处理，立即重排。
- 未命中紧急词：进入缓冲区（`DEFERRED`），不打断当前主线。
- AI 判定失败：回退规则判定；规则仍无法判断时默认缓冲。

## 8. 提醒规则与幂等策略

- **开始前提醒**：任务开始前 `10` 分钟触发。
- **进行中提醒**：每 `15` 分钟播报已用时与剩余时长。
- **结束后提醒**：任务结束时或被标记完成后触发。
- **去重规则**：同任务、同提醒阶段、同时间窗仅允许一次发送（`reminder_dedup_key`）。
- **重试规则**：发送失败最多重试 `3` 次，指数退避（1m/2m/4m）。

## 9. 数据库核心表（初版）

- `user_profile`: 用户基础信息、时区、启用状态。
- `task_plan`: 计划任务、优先级、状态、计划/实际时长。
- `memory_feedback`: 任务执行反馈、效率评分、向量记忆。

详细 DDL 见：

- `src/main/resources/db/migration/V1__init_core_tables.sql`
- `docs/database/core-ddl.sql`

## 10. API 契约

- MVP API 契约文档：`docs/api/mvp-contract.md`
- 微信网关切换文档：`docs/wechat-gateway-switching.md`
- 微信通道验收手册：`docs/wechat-channel-finalization-acceptance.md`

## 11. 下一步建议

- 创建分支：`feat/interrupt-replanning-engine`
- 实现可插拔重排策略（贪心 + 优先级 + 截止时间约束）。
- 增加微信消息事件到任务命令解析器（文本/语音转文本统一入口）。

## 12. 变更记录与风险跟踪（强制）

- 版本变更记录：`CHANGELOG.md`
- 已知问题与潜在风险：`docs/known-issues.md`

每次版本更新必须同步维护上述文档，至少记录：

- 本次解决的问题或修复的 bug；
- 仍可能出现的 bug、风险与后续处理计划。

## 13. 每天收工一键上传 GitHub

为了满足“本地代码优先覆盖远端”的同步方式，项目内置了脚本：

- `scripts/eod_push.sh`

### 9.1 首次使用（只需一次）

```bash
chmod +x scripts/eod_push.sh
```

### 9.2 每天收工一条命令

```bash
./scripts/eod_push.sh "chore(eod): 今天的开发收工"
```

如果不传提交信息，脚本会自动生成带时间戳的 commit message。

### 9.3 脚本行为说明

脚本会自动执行：

1. `git add -A`
2. 若有改动则 `git commit`
3. `git push --force-with-lease origin main`

这意味着远端 `main` 会以你本地 `main` 为准（适合你当前“本地优先”的工作流）。

### 9.4 可选：给脚本做一个短命令别名

可以在 `~/.zshrc` 加一行（可选）：

```bash
alias eodpush='cd /Users/lei/Desktop/TimeManager && ./scripts/eod_push.sh'
```

之后你每天只要执行：

```bash
eodpush "chore(eod): 今天收工"
```

### 9.5 每晚 21:00 自动上传（macOS）

项目提供了自动安装脚本（基于 `launchd`）：

```bash
chmod +x scripts/setup_auto_eod_push.sh
./scripts/setup_auto_eod_push.sh
```

安装后会在每天 `21:00` 自动执行：

- `./scripts/eod_push.sh "chore(eod): daily auto sync"`

常用检查命令：

```bash
launchctl print gui/$(id -u)/com.timeagent.eodpush
```

日志位置：

- `~/Library/Logs/TimeManager/auto-eod-push.log`
- `~/Library/Logs/TimeManager/launchd-stdout.log`
- `~/Library/Logs/TimeManager/launchd-stderr.log`

取消自动任务：

```bash
launchctl bootout gui/$(id -u) ~/Library/LaunchAgents/com.timeagent.eodpush.plist
rm -f ~/Library/LaunchAgents/com.timeagent.eodpush.plist
```

## 14. 轻量云服务器部署（阿里云/腾讯云）

项目已内置基于 GitHub Actions + SSH + Docker Compose 的部署链路，适用于单机轻量云服务器。

### 14.1 服务器准备

1. 安装 Docker 与 Docker Compose。
2. 在服务器创建部署目录（例如 `/opt/time-agent`）。
3. 准备环境变量文件：`/opt/time-agent/.env`（可参考 `deploy/.env.server.example`）。

### 14.2 GitHub Environment 配置

按环境（`dev/staging/prod`）在 GitHub Environment 中配置：

- `vars.DEPLOY_PATH`：服务器部署路径（例：`/opt/time-agent`）
- `vars.APP_URL`：该环境访问地址（例：`https://your-domain`）

Secrets：

- `DEPLOY_HOST`
- `DEPLOY_PORT`
- `DEPLOY_USER`
- `DEPLOY_SSH_KEY`
- `GHCR_USERNAME`
- `GHCR_TOKEN`

### 14.3 流水线行为

- PR：执行测试与构建门禁，不发布。
- main push：自动构建镜像并部署到 `dev`。
- 手动触发 `workflow_dispatch`：可选择 `dev/staging/prod` 部署。
- 发布失败：自动触发远程回滚脚本。

