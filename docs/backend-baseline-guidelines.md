# Backend Baseline Guidelines

## 统一异常处理

- 业务异常统一使用 `BizException` 抛出。
- 错误码统一由 `ErrorCode` 枚举维护，禁止业务代码硬编码字符串错误码。
- `GlobalExceptionHandler` 负责将异常转为统一响应结构 `ApiResponse`。

## DTO 边界约束

- Controller 不直接暴露 Entity。
- 对外接口返回 DTO，由 Mapper 执行 Entity -> DTO 转换。
- Entity 仅在 Repository/Service 内部使用。

## 时间与时区策略

- 全局时间读取统一通过 `TimeProvider`。
- 默认时区由 `time-agent.timezone` 配置。
- 与“今日”相关计算优先使用用户时区（`UserTimeZoneResolver`），无用户配置时回退默认时区。
- 存储层继续使用 `OffsetDateTime`。

## 审计字段维护

- 创建时需设置 `createdAt` 与 `updatedAt`。
- 更新时必须刷新 `updatedAt`。
- 审计时间来源统一为 `TimeProvider`，避免多处直接 `now()`。

## 事务边界规范

- Service 写操作使用事务。
- 纯读方法使用 `@Transactional(readOnly = true)`。
- 定时任务避免在长事务内执行外部网络调用，优先将事务范围收敛到数据库更新。