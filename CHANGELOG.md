# Changelog

本文件用于记录 Time-Agent 每次版本更新，必须按时间持续维护。

## 记录规范（每次更新必须填写）

- 版本号 / 日期 / 负责人
- 本次改动摘要
- 本次已解决问题或修复的 bug
- 已知未解决问题、潜在风险、可能出现的新问题
- 回滚方案（如适用）

## [0.1.18] - 2026-04-27

### 新增

- C1 云服务器部署加固：工作流改为 SSH + Docker Compose 远程部署，适配阿里云/腾讯云轻量服务器。
- 新增服务器部署模板：`deploy/docker-compose.server.yml`、`deploy/.env.server.example`。
- 新增监控告警规则：`deploy/monitoring/prometheus-alert-rules.yml`。
- 新增可观测值班手册：`docs/observability-alerting-runbook.md`。
- 新增业务指标服务 `BusinessMetricsService`，统一记录命令、提醒、重排、错误码指标。

### 已解决问题 / Bug 修复

- 完成 C1 代码侧落地：支持分环境远程部署、健康检查、失败自动回滚。
- 完成 C2 核心埋点：命令成功率、提醒成功率、重排失败率、错误码维度指标全部落地到 Prometheus 指标面。
- `GlobalExceptionHandler` 增加错误码指标上报，支持错误码看板与告警联动。

### 已知问题 / 潜在风险

- C1 仍需在 GitHub Environment 补齐 `DEPLOY_*` 与 `APP_URL` 变量后才能真实触发远程发布。
- C2 告警规则已提供，但 Prometheus/Grafana 实例接入与面板导入仍需运维侧执行。

## [0.1.17] - 2026-04-27

### 新增

- B3 收尾：`CompleteTaskCommandExecutor` 现在会在任务完成回执中附带学习解释（若有）。
- 新增 `ScheduleService.latestLearningExplanation(taskId)`，用于微信回执读取最近一次学习解释。
- 新增 `MemoryFeedbackRepository.findTopByTaskIdOrderByCreatedAtDesc(...)` 支持按任务取最新学习反馈。
- C1 加固：重写 `.github/workflows/deploy.yml` 为完整 CI/CD 流水线（质量门禁、镜像构建推送、分环境部署、健康检查、失败回滚）。
- 新增 C1 部署脚本：`scripts/cicd/deploy.sh`、`scripts/cicd/health-check.sh`、`scripts/cicd/rollback.sh`。
- 新增测试 `CompleteTaskCommandExecutorTest` 覆盖学习解释透出。

### 已解决问题 / Bug 修复

- 修复 B3 “解释仅内部可见”的缺口，用户在微信完成任务后可直接看到学习建议依据。
- 修复 C1 流水线仅单 job 占位的问题，补齐从测试到部署的可执行链路骨架。

### 已知问题 / 潜在风险

- C1 部署脚本当前为通用占位实现，需要按目标运行环境替换为真实 `kubectl/helm/ssh` 发布命令。
- C1 健康检查依赖 `APP_URL` 环境变量；若未配置对应环境变量，部署 job 会失败并触发回滚脚本。

## [0.1.16] - 2026-04-27

### 新增

- 完成 B3 学习闭环增强第一阶段：`LearningFeedbackService` 新增样本质量过滤（异常值剔除）策略。
- 新增时间衰减权重（recency decay），相似样本加权从“仅相似度”升级为“相似度 + 新近性”。
- 新增任务类型画像分桶（`LEARNING/WORK/HOUSEHOLD/GENERAL`）并参与样本筛选。
- 新增建议解释字段输出：学习反馈 `note` 记录“样本数、权重策略、建议时长、距离明细”。
- 扩展向量检索投影字段（`plannedDurationMinutes`、`note`、`createdAt`）用于 B3 计算。
- 新增 B3 测试场景：异常样本与分桶不匹配样本过滤验证。

### 已解决问题 / Bug 修复

- 修复学习建议对历史异常样本敏感的问题，降低极端样本导致的时长漂移风险。
- 修复旧样本与新样本同权导致建议滞后的问题，提高近期行为对建议的影响。
- 修复学习建议“黑盒化”问题，输出可解释文本方便追踪与审计。

### 已知问题 / 潜在风险

- 当前任务分桶仍为关键词启发式，后续可升级为“规则 + 语义分类”并引入置信度。
- 学习解释目前写入 `note` 与日志，后续建议在 API/微信回复中显式透出给用户。

## [0.1.15] - 2026-04-27

### 新增

- 完成 B2 命令语义增强第一阶段：`SimpleCommandParser` 支持“规则 + 轻量语义判定”混合识别。
- 新增口语化意图识别样式：`搞定/做完`（完成）、`开工/搞起来`（开始）、`晚点做/稍后做/等会做`（推迟）、`不用做/先取消`（取消）、“今天要做什么”（今日查询）。
- 多轮消歧确认增强：`DialogueOrchestrator` 支持“我选第二个 / 选第2项 / 任务名包含匹配”等复杂确认表达。
- 上下文引用恢复增强：`WechatSessionContextService` 扩展到 `DEFER_TASK/CANCEL_TASK`，支持“那个任务/这个任务”等指代回填。
- 新增 B2 测试覆盖：`SimpleCommandParserTest`、`DialogueOrchestratorTest`、`WechatSessionContextServiceTest`。

### 已解决问题 / Bug 修复

- 修复口语化命令识别不足导致的重试率偏高问题，提升高频自然表达可识别性。
- 修复消歧环节仅支持纯数字选择的问题，降低澄清轮交互成本。
- 修复上下文引用仅覆盖“开始/完成”的限制，避免“晚点做那个任务”类命令丢失上下文。

### 已知问题 / 潜在风险

- 当前“轻量语义判定”仍主要是规则归一化，尚未引入语义向量排序或意图置信度模型。
- “第一个但晚点”这类跨意图复合回复仍未做结构化拆分（后续 B2/B3 可继续增强）。

## [0.1.14] - 2026-04-27

### 新增

- B1 重排引擎 v2 增强：`ReplanRequest` 新增约束字段 `dayEnd` 与 `maxBufferedTasks`。
- 新增冲突类型 `BUFFER_CAPACITY_EXCEEDED`，并补充冲突文案映射。
- 新增非紧急插单缓冲区容量校验与“当天结束边界”约束。
- 新增/扩展重排测试：`GreedyReplanStrategyTest` 增加缓冲容量超限场景。
- A4 审计自动化校验测试：`AuditingAnnotationsTest`。

### 已解决问题 / Bug 修复

- 完成 A4 验收：启用 JPA Auditing、核心实体审计注解覆盖、清理手工时间戳写入。
- 完成 B1 阶段性增强：重排引擎可处理缓冲区容量约束与日终边界冲突，冲突解释更清晰。
- 修复受 A4 影响的测试上下文问题：`WebMvcTest` 引入 `JpaMetamodelMappingContext` mock 后全量测试恢复通过。

### 已知问题 / 潜在风险

- B1 目前仍属于规则+启发式策略，复杂全局最优求解（多目标约束优化）仍是后续迭代项。
- `maxBufferedTasks` 当前在服务层使用固定值，后续建议配置化并按用户偏好动态调整。

## [0.1.13] - 2026-04-27

### 新增

- 完成 A4 审计自动化基础：在应用入口启用 `@EnableJpaAuditing`。
- 为核心实体补充审计注解与监听器：`TaskEntity`、`UserProfileEntity`、`FixedScheduleEntity`、`ReminderOutboxEventEntity`、`MemoryFeedbackEntity`、`CommandInboxEntity`、`WechatConversationStateEntity`、`WechatSessionContextEntity`、`WechatDisambiguationCandidateEntity`。
- 新增 A4 审计校验测试：`AuditingAnnotationsTest`（无额外依赖，校验启用状态与关键注解）。

### 已解决问题 / Bug 修复

- 清理服务层手工维护审计时间戳逻辑（`setCreatedAt/setUpdatedAt`），改由 JPA Auditing 自动填充，降低遗漏风险。
- 同步修复受影响的重排策略测试构造器参数不匹配问题，回归测试恢复通过。

### 已知问题 / 潜在风险

- 当前 `AuditingAnnotationsTest` 主要验证注解与启用状态；若需要数据库级行为证明，可在网络稳定环境增加 `@DataJpaTest` + 内嵌库行为测试。
- A3 中“token 级精确成本统计”仍未完成（当前为治理埋点 + 配置估算成本）。

## [0.1.12] - 2026-04-27

### 新增

- 新增 `DeepSeekDecisionAgentTest`，覆盖 A3 决策治理接入与降级回退行为。
- 扩展 `AiCapability`，新增 `DECISION` 能力标识。

### 已解决问题 / Bug 修复

- 完成 A2 复核：提醒链路 Outbox（事件落库、分发重试、死信）实现与测试通过。
- 完成 A3 核心改造：`DeepSeekDecisionAgent` 接入 `AiGateway`，决策调用统一纳入超时/重试/熔断/限流治理。
- 完成 A3 Prompt 对齐：决策链路接入 `PromptTemplateRegistry`（`decision/interrupt-priority/v1`）。
- 保留降级兜底：AI 不可用时回退规则判定，不阻断主业务。

### 已知问题 / 潜在风险

- 决策链路已接入治理，但当前 `callDecisionModel` 解析仍为单标签输出（`IMMEDIATE/BUFFERED`），后续可扩展结构化 JSON 输出提升可解释性。
- AI 成本统计在 `DECISION` 维度暂未做单独估算策略（当前按治理框架统一埋点，成本字段主要针对 embedding 配置）。

## [0.1.11] - 2026-04-27

### 新增

- 新增提醒 Outbox 模型：`reminder_outbox_event`（迁移 `V7__phaseA2_reminder_outbox.sql`）。
- 新增领域对象与仓储：`ReminderOutboxEventEntity`、`ReminderOutboxEventRepository`、`ReminderOutboxStatus`。
- 新增补偿调度器 `ReminderOutboxDispatcher`，负责出站投递、重试退避与死信标记。
- 新增 A2 测试覆盖：`ReminderOutboxDispatcherTest`，并更新 `ReminderSchedulerTest` 适配 Outbox 流程。

### 已解决问题 / Bug 修复

- 修复提醒链路“发送成功但状态未落库”非原子风险：改为先事务落库 Outbox，再异步投递。
- 修复提醒发送逻辑与扫描逻辑强耦合问题：`ReminderScheduler` 仅负责产出事件，发送动作转移到 Dispatcher。
- 修复提醒失败补偿缺失问题：新增 `RETRY/DEAD` 状态与失败审计落库。

### 已知问题 / 潜在风险

- 当前 Outbox 仍是单实例轮询分发，后续多实例部署需增加分布式抢占/锁策略避免重复消费竞争。
- 死信事件已落库但尚未提供管理端“人工重放”接口，当前需通过数据库运维方式处理。

## [0.1.10] - 2026-04-27

### 新增

- 新增后续全量执行路线图文档：`docs/next-steps-full-roadmap.md`。
- 路线图覆盖 Milestone A~D，包含每阶段目标、任务、验收标准、测试要点、建议分支与严格执行顺序。

### 已解决问题 / Bug 修复

- 解决“后续工作项分散在多处文档、难以整体执行”的问题，形成统一后续任务主清单。

### 已知问题 / 潜在风险

- 路线图为当前状态下的计划基线，后续若需求或通道策略变化，需要在迭代收口时同步更新该文档以避免执行漂移。

## [0.1.9] - 2026-04-27

### 新增

- 新增 `WechatDebugController`，并通过 `@Profile({"local","dev"})` 将 `/api/v1/schedules/wechat/debug` 限制在开发环境。
- 新增提醒去重键测试 `ReminderDedupKeyBuilderTest` 与调度回归场景 `shouldSkipPostEndWhenAlreadySentOnce`。
- 新增 Mockito 测试环境配置：`src/test/resources/mockito-extensions/org.mockito.plugins.MockMaker`，固定使用 subclass mock maker。

### 已解决问题 / Bug 修复

- 修复 Maven 构建阻断：补齐 `resilience4j` 依赖版本声明，消除 POM 解析错误。
- 修复 Flyway 迁移版本冲突：重排迁移脚本为 `V1..V6` 唯一序列。
- 修复 `POST_END` 可能重复提醒问题：增加 `lastReminderStage` 保护与稳定去重键。
- 修复调试接口生产暴露风险：正式接口与调试入口解耦，默认 profile 下不注册调试路由。

### 已知问题 / 潜在风险

- `ScheduleControllerTest` 对未暴露调试路由的断言依赖全局异常处理（当前返回 `TA-5000`），后续可通过关闭静态资源映射改为标准 404。
- 提醒链路仍是“发送后更新状态”流程，极端故障下仍可能出现发送与持久化不原子。

## [0.1.8] - 2026-04-27

### 新增

- 新增 AI 治理入口：`AiGateway` 与 `AiGatewayImpl`，统一封装 embedding 调用链路。
- 新增 AI 治理配置：超时、重试、熔断、限流与成本估算参数（`time-agent.ai.governance.*`）。
- 新增 AI 可观测组件：`AiObservabilityService`、`AiDecisionLogger`，沉淀调用耗时/错误码/估算成本与脱敏决策日志。
- 新增 Prompt 模板版本化能力：`PromptTemplateRegistry` 与模板目录 `src/main/resources/prompts/**`。
- 新增治理文档：`docs/agent-governance-v1.md`。

### 已解决问题 / Bug 修复

- 修复“学习链路模型调用缺乏统一治理”的问题，embedding 调用已接入统一网关并支持治理降级。
- 修复“模型调用可观测性不足”的问题，新增统一指标与可追溯日志字段。
- 修复“Prompt 模板缺少版本化管理”的问题，支持按 `templateKey + version` 加载与默认版本回退。

### 已知问题 / 潜在风险

- 当前成本统计为估算值（配置常量），未接入上游返回 token 计费明细。
- 决策治理已在 embedding 接口生效，chat/decision 场景将在后续阶段接入同一网关。

## [0.1.7] - 2026-04-27

### 新增

- 新增 Phase 4 迁移脚本 `V4__phase4_learning_loop.sql`，扩展用户学习参数并补充学习反馈索引。
- 新增学习闭环组件：`LearningFeedbackService`、`EfficiencyModel`、`EmbeddingService`、`OpenAiEmbeddingService`。
- 新增向量检索仓储 `MemoryFeedbackVectorRepository`，支持 pgvector 相似样本查询与耗时聚合。
- 新增学习闭环文档：`docs/habit-learning-loop-v1.md`。

### 已解决问题 / Bug 修复

- 修复“完成任务后未沉淀学习反馈”的缺口，接入 `completeTask -> memory_feedback` 自动写入。
- 修复“相似任务预计耗时无法估计”的缺口，接入真实 embedding + 相似样本 topK 建议时长。
- 修复“学习结果未回写排期参数”的缺口，支持未来同名任务时长限幅修正与用户效率参数更新。
- 修复“学习链路失败影响主流程”的风险，改为 best-effort 降级并记录结构化日志。

### 已知问题 / 潜在风险

- 学习链路依赖外部 embedding 服务，服务波动时会降级为仅完成主流程。
- 向量检索当前为同用户 topK 简化策略，后续可增强语义过滤与样本加权。

## [0.1.8] - 2026-04-27

### 新增

- 新增 Phase 3 Full 多轮编排组件：`DialogueOrchestrator`、`DialogueOrchestrationResult`、`DialogueState`。
- 新增多轮会话与候选消歧数据模型：`wechat_conversation_state`、`wechat_disambiguation_candidate`（迁移 `V6__phase3_full_dialogue.sql`）。
- 新增会话状态与候选仓储：`WechatConversationStateRepository`、`WechatDisambiguationCandidateRepository`。
- 新增任务候选检索接口：`ScheduleService.findActiveTaskCandidates(...)`，用于命令歧义分流。
- 新增 Full 相关测试：`DialogueOrchestratorTest`，并扩展 `WechatyGatewayTest` 覆盖澄清即时回复路径。

### 已解决问题 / Bug 修复

- 修复“模糊任务名直接命中首个任务”的误执行风险，改为候选澄清后再执行。
- 修复“开始/完成 它/刚才那个”无法承接上文的问题，增加引用回填语义。
- 修复网关仅单轮直执的问题，支持澄清轮与选择轮的对话闭环。

### 已知问题 / 潜在风险

- 当前候选排序仍为规则优先，尚未接入语义向量与置信度评分。
- 澄清轮当前以序号选择为主，复杂自然表达（如“第一个但晚点”）仍需后续增强。

## [0.1.6] - 2026-04-27

### 新增

- 新增 Phase 3 命令总线骨架：`CommandBus`、`CommandExecutor`、`CommandExecutorRegistry` 与各命令执行器实现。
- 新增微信入站幂等基础设施：`command_inbox` 表（迁移 `V5__phase3_command_bus.sql`）与 `IncomingMessageDedupService`。
- 新增轻量会话上下文：`wechat_session_context` 表与 `WechatSessionContextService`，支持“开始/完成”省略任务名回填。
- 新增命令扩展：`推迟`、`取消`、`缓冲区查看`，并补齐 `ScheduleService` 对应能力。
- 新增命令链路测试：命令总线、幂等、防抖、会话回填、解析器与网关回归测试。

### 已解决问题 / Bug 修复

- 修复微信命令处理在网关内集中 `switch` 的耦合问题，拆分为可扩展执行器模型。
- 修复重复消息可能重复执行业务的问题，优先使用 external messageId 去重，缺失时回退 fingerprint 去重。
- 修复“开始/完成”命令必须显式带任务名的问题，增加会话上下文回填机制。

### 已知问题 / 潜在风险

- 命令参数抽取仍为规则正则实现，复杂自然语言表达（如“下午再做”）识别能力有限。
- fingerprint 去重采用时间窗策略，极端情况下可能误伤短时间内同文重复但有意重试的操作。

## [0.1.5] - 2026-04-27

### 新增

- 新增 Phase 2 提醒引擎核心组件：`ReminderStageResolver`、`ReminderDedupKeyBuilder`、`ReminderRetryPolicy`、`ReminderProgressCalculator`、`ReminderTemplateProvider`。
- 新增提醒失败审计表迁移 `V3__phase2_reminder_engine.sql`，并落地实体与仓储 `ReminderFailureLogEntity/ReminderFailureLogRepository`。
- 新增提醒配置项：`max-retry-attempts`、`retry-base-minutes`、`scan-ahead-minutes`，支持退避与扫描窗口参数化。
- 新增提醒相关单元测试：阶段判定、重试退避、进度公式、模板渲染及调度失败分支。

### 已解决问题 / Bug 修复

- 修复提醒阶段依赖字符串字面量的问题，改为 `ReminderStage` 枚举与统一判定组件。
- 修复提醒扫描条件未结合 `next_reminder_at` 的问题，使重试退避时间可驱动下一次扫描触发。
- 修复提醒文案与进度计算耦合在调度器中的问题，完成模板层与进度计算层解耦。

### 已知问题 / 潜在风险

- 提醒发送与状态持久化仍存在短暂非原子窗口；本次通过失败审计日志与去重策略降低重复提醒概率，但未引入 outbox 事务消息。
- 当前 `@Scheduled` 固定 5 分钟扫描周期在高并发多实例场景下仍需进一步治理（分布式锁/队列化）。

## [0.1.4] - 2026-04-27

### 新增

- 新增 Phase 1 数据模型迁移：`task_plan.deadline`、`task_plan.movable` 与 `fixed_schedule` 表。
- 新增重排领域模型：`ReplanRequest`、`ReplanResult`、`ConflictDetail`。
- 新增重排规则组件：`TaskScoringPolicy`、`ScheduleConstraintChecker`、`ConflictDetector`、`FallbackPolicy`。
- 新增文档：`docs/replan-engine-v1.md`，并更新 `docs/api/mvp-contract.md` 的 Phase 1 响应契约。
- 新增 Phase 1 测试：重排策略、冲突检测、回退策略、微信可解释输出测试。

### 已解决问题 / Bug 修复

- 修复插单链路缺少结构化重排结果的问题，支持冲突、回退与解释摘要输出。
- 修复错误码契约文档与实现不一致的问题（`TA-4041/4042`、`TA-5000`）。
- 修复重排规则未纳入截止时间与固定日程约束的问题，支持 v1 可解释重排。

### 已知问题 / 潜在风险

- 当前重排算法仍为规则型实现，复杂多约束场景下不保证全局最优。
- 调度发送与持久化链路仍非原子，极端失败场景可能产生重复提醒。

## [0.1.3] - 2026-04-27

### 新增

- 新增统一异常与响应基础设施：`ErrorCode`、`BizException`、`GlobalExceptionHandler`、`ApiResponse`。
- 新增时间基线组件：`TimeConfiguration`、`TimeProvider`、`UserTimeZoneResolver`。
- 新增接口边界模型：`TaskDTO` 与 `TaskMapper`。
- 新增基线文档：`docs/error-codes.md`、`docs/backend-baseline-guidelines.md`。
- 新增 Phase 0 测试：Controller、全局异常、Scheduler 场景测试。

### 已解决问题 / Bug 修复

- 修复错误码在业务逻辑中分散硬编码的问题，统一由错误码枚举管理并映射 HTTP 状态。
- 修复 Controller 直接暴露实体模型的问题，改为统一返回 DTO。
- 修复时区计算硬编码 `Asia/Shanghai` 的问题，改为优先用户时区并支持默认回退。
- 修复提醒扫描在方法级事务内执行外部消息发送的问题，缩小事务边界以降低长事务风险。

### 已知问题 / 潜在风险

- 当前审计字段仍为手动维护策略，尚未引入 JPA Auditing 自动化。
- 提醒任务在多实例部署场景下尚无分布式去重锁，后续需结合调度治理完善。

## [0.1.2] - 2026-04-27

### 新增

- 新增临时后端分步开发文档：`docs/backend-development-flow-temp.md`。
- 文档覆盖 Phase 0~6 的目标、任务、测试重点、建议分支与多 Agent 并行策略。

### 已解决问题 / Bug 修复

- 解决“当前开发路径依赖口头沟通，执行节奏易偏移”的问题，形成可执行分阶段流程。

### 已知问题 / 潜在风险

- 当前文档为临时版，后续实施过程中可能因架构调整需要频繁更新。
- 若多 Agent 并行时未执行统一收口，可能出现流程文档与实际实现偏差。

## [0.1.1] - 2026-04-27

### 新增

- 增补 MVP DoD、状态机、插单矩阵、提醒规则与 API 契约文档。
- 增加命令解析层，支持“插单/开始/完成/今日计划”微信文本协议。
- 增加可插拔重排策略 `ReplanStrategy`，实现贪心顺延算法版本。
- 增加提醒去重字段与扫描索引，支持开始前/进行中/结束后提醒阶段。
- 增加 `application-local.yml`、`.env.example`、`Dockerfile`、`docker-compose.yml`。
- 增加 GitHub Actions 工作流 `.github/workflows/deploy.yml`（MVP 版）。

### 已解决问题 / Bug 修复

- 修复“非紧急插单直接丢弃”的问题，改为入缓冲区并持久化。
- 修复“AI 决策失败无兜底”的问题，增加规则回退与默认缓冲策略。
- 修复“提醒重复触达缺少去重键”的问题，增加 dedup key 机制。

### 已知问题 / 潜在风险

- 当前重排仍为规则版，不保证复杂约束场景下全局最优。
- Wechaty 通道仅实现 MVP 入口骨架，仍需真实连接稳定性验证。
- 提醒失败重试为轻量实现，尚未引入消息队列与死信治理。

## [0.1.0] - 2026-04-27

### 新增

- 初始化 Spring Boot 3.x + Java 21 工程骨架。
- 建立 Controller / Service / Agent / Repository 分层目录。
- 增加 PostgreSQL + pgvector + Flyway 基础集成配置。
- 新增核心表初版 DDL：`user_profile`、`task_plan`、`memory_feedback`。
- 新增 `README.md` 架构图与开发规范说明。
- 新增 `SKILL.md` 作为项目级执行准则。

### 已解决问题 / Bug 修复

- 解决“项目无统一规范导致后续实现偏移”的初始化问题（通过 `SKILL.md` 强约束）。
- 解决“缺少核心数据模型导致无法推进业务编码”的问题（通过 DDL 初版落地）。

### 已知问题 / 潜在风险

- 真实微信托管通道（企业微信 API vs Wechaty）尚未完成可用性验证，存在接入策略变更风险。
- 重排算法目前仅有骨架，尚未实现生产级约束求解与冲突恢复。
- DeepSeek 模型参数、重试策略与限流治理未落地，存在高峰期稳定性风险。